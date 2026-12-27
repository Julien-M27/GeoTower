use jni::objects::{JByteArray, JClass, JDoubleArray, JIntArray, JObject, JObjectArray, JString, JValue};
use jni::sys::{jboolean, jbyteArray, jdouble, jdoubleArray, jint, jstring, JNI_TRUE};
use jni::JNIEnv;
use serde::Deserialize;
use std::collections::HashMap;

mod builder;
mod canada;
mod coverage;
mod geojson;
mod outages;
mod parsing;
mod radio;
mod schema;

pub struct BuildErr(pub String);

impl From<String> for BuildErr {
    fn from(s: String) -> Self { Self(s) }
}
impl From<&str> for BuildErr {
    fn from(s: &str) -> Self { Self(s.to_string()) }
}
impl From<rusqlite::Error> for BuildErr {
    fn from(e: rusqlite::Error) -> Self { Self(e.to_string()) }
}

pub type BResult<T> = Result<T, BuildErr>;

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BuildRequest {
    #[serde(default = "default_country_code")]
    pub country_code: String,
    pub pack_mobile: bool,
    pub pack_radio: bool,
    pub allowed_service_mask: i32,
    pub data_zip_path: String,
    pub ref_zip_path: Option<String>,
    pub observatoire_csv_path: Option<String>,
    pub arcep_csv_paths: Vec<String>,
    pub built_mobile_path: String,
    pub staging_mobile_path: String,
    pub built_radio_path: String,
    pub staging_radio_path: String,
    pub version: String,
    pub zip_version: String,
    pub quarterly_version: Option<String>,
    pub total_ram_bytes: i64,
    pub communes: HashMap<String, String>,
    pub departments: HashMap<String, DepartmentRef>,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct DepartmentRef {
    pub code: String,
    pub name: String,
    pub region_code: String,
    pub area_km2: Option<f64>,
    pub population: Option<i64>,
    pub population_year: Option<String>,
}

fn default_country_code() -> String {
    "FR".to_string()
}

pub trait ProgressSink {
    fn emit(&mut self, phase_ordinal: i32, percent: i32, detail: Option<&str>, processed: i64);
    fn check_paused_or_cancelled(&mut self) -> Result<(), String>;
}

struct JniProgressSink<'local, 'a> {
    env: &'a mut JNIEnv<'local>,
    callback: &'a JObject<'local>,
}

impl<'local, 'a> ProgressSink for JniProgressSink<'local, 'a> {
    fn emit(&mut self, phase_ordinal: i32, percent: i32, detail: Option<&str>, processed: i64) {
        let j_detail = match detail {
            Some(s) => match self.env.new_string(s) {
                Ok(js) => js.into(),
                Err(_) => JObject::null(),
            },
            None => JObject::null(),
        };
        if self
            .env
            .call_method(
                self.callback,
                "onProgress",
                "(IILjava/lang/String;J)V",
                &[
                    JValue::Int(phase_ordinal),
                    JValue::Int(percent),
                    JValue::Object(&j_detail),
                    JValue::Long(processed),
                ],
            )
            .is_err()
        {
            let _ = self.env.exception_clear();
        }
        let _ = self.env.delete_local_ref(j_detail);
    }

    fn check_paused_or_cancelled(&mut self) -> Result<(), String> {
        let res = self.env.call_method(self.callback, "checkControl", "()I", &[]);
        match res {
            Ok(v) => match v.i() {
                Ok(1) => Err("CANCELLED".to_string()),
                _ => Ok(()),
            },
            Err(_) => {
                let _ = self.env.exception_clear();
                Ok(())
            }
        }
    }
}

#[no_mangle]
pub extern "system" fn Java_fr_geotower_data_build_RustDbBuilder_nativeBuildDatabases<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    config_json: JString<'local>,
    callback: JObject<'local>,
) -> jstring {
    let json_str: String = match env.get_string(&config_json) {
        Ok(s) => s.into(),
        Err(e) => {
            return env
                .new_string(format!("Erreur lecture config JNI: {e}"))
                .map(|s| s.into_raw())
                .unwrap_or(std::ptr::null_mut());
        }
    };

    let req: BuildRequest = match serde_json::from_str(&json_str) {
        Ok(r) => r,
        Err(e) => {
            return env
                .new_string(format!("Erreur JSON config Rust: {e}"))
                .map(|s| s.into_raw())
                .unwrap_or(std::ptr::null_mut());
        }
    };

    let mut sink = JniProgressSink {
        env: &mut env,
        callback: &callback,
    };

    let result = if req.country_code.eq_ignore_ascii_case("CA") {
        canada::run_build_canada(&req, &mut sink)
    } else {
        builder::run_build(&req, &mut sink)
    };
    match result {
        Ok(()) => env
            .new_string("")
            .map(|s| s.into_raw())
            .unwrap_or(std::ptr::null_mut()),
        Err(err) => env
            .new_string(err.0)
            .map(|s| s.into_raw())
            .unwrap_or(std::ptr::null_mut()),
    }
}

#[no_mangle]
pub extern "system" fn Java_fr_geotower_data_RustNativeEngine_nativeParseSitesHsGeoJson<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    json: JString<'local>,
) -> jbyteArray {
    let json_str: String = match env.get_string(&json) {
        Ok(s) => s.into(),
        Err(_) => return std::ptr::null_mut(),
    };
    match outages::parse_sites_hs_geojson_to_binary(&json_str) {
        Ok(bytes) => env
            .byte_array_from_slice(&bytes)
            .map(JByteArray::into_raw)
            .unwrap_or(std::ptr::null_mut()),
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_fr_geotower_data_RustNativeEngine_nativeParseBdTopoBuildings<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    json: JString<'local>,
) -> jbyteArray {
    let json_str: String = match env.get_string(&json) {
        Ok(s) => s.into(),
        Err(_) => return std::ptr::null_mut(),
    };
    match coverage::parse_bdtopo_buildings_to_binary(&json_str) {
        Ok(bytes) => env
            .byte_array_from_slice(&bytes)
            .map(JByteArray::into_raw)
            .unwrap_or(std::ptr::null_mut()),
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_fr_geotower_data_RustNativeEngine_nativeSolveViewshedSector<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    bearings: JDoubleArray<'local>,
    ray_lengths: JIntArray<'local>,
    distances_flat: JDoubleArray<'local>,
    ground_flat: JDoubleArray<'local>,
    site_ground_m: jdouble,
    max_radius_m: jdouble,
    ant_azimut_deg: jdouble,
    ant_tx_height_m: jdouble,
    ant_omni: jboolean,
    freq_mhz: jint,
    curvature: jboolean,
    fresnel: jboolean,
    tilt_deg: jdouble,
    vertical_beamwidth_deg: jdouble,
    theta3db_deg: jdouble,
    pattern_am_db: jdouble,
    gain_threshold_db: jdouble,
    receiver_height_m: jdouble,
) -> jdoubleArray {
    let read_f64 = |arr: &JDoubleArray<'local>| -> Option<Vec<f64>> {
        let len = env.get_array_length(arr).ok()? as usize;
        let mut buf = vec![0.0f64; len];
        env.get_double_array_region(arr, 0, &mut buf).ok()?;
        Some(buf)
    };
    let read_i32 = |arr: &JIntArray<'local>| -> Option<Vec<i32>> {
        let len = env.get_array_length(arr).ok()? as usize;
        let mut buf = vec![0i32; len];
        env.get_int_array_region(arr, 0, &mut buf).ok()?;
        Some(buf)
    };

    let (Some(b), Some(rl), Some(df), Some(gf)) = (
        read_f64(&bearings),
        read_i32(&ray_lengths),
        read_f64(&distances_flat),
        read_f64(&ground_flat),
    ) else {
        return std::ptr::null_mut();
    };

    let res = coverage::solve_viewshed_sector(
        &b,
        &rl,
        &df,
        &gf,
        site_ground_m,
        max_radius_m,
        ant_azimut_deg,
        ant_tx_height_m,
        ant_omni == JNI_TRUE,
        freq_mhz,
        curvature == JNI_TRUE,
        fresnel == JNI_TRUE,
        tilt_deg,
        vertical_beamwidth_deg,
        theta3db_deg,
        pattern_am_db,
        gain_threshold_db,
        receiver_height_m,
    );

    let Ok(out) = env.new_double_array(res.len() as i32) else {
        return std::ptr::null_mut();
    };
    if env.set_double_array_region(&out, 0, &res).is_err() {
        return std::ptr::null_mut();
    }
    out.into_raw()
}

#[no_mangle]
pub extern "system" fn Java_fr_geotower_data_RustNativeEngine_nativeBuildAzimuthRaysGeoJson<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    start_lons: JDoubleArray<'local>,
    start_lats: JDoubleArray<'local>,
    end_lons: JDoubleArray<'local>,
    end_lats: JDoubleArray<'local>,
    colors_rgb: JIntArray<'local>,
) -> jstring {
    let read_f64 = |arr: &JDoubleArray<'local>| -> Option<Vec<f64>> {
        let len = env.get_array_length(arr).ok()? as usize;
        let mut buf = vec![0.0f64; len];
        env.get_double_array_region(arr, 0, &mut buf).ok()?;
        Some(buf)
    };
    let read_i32 = |arr: &JIntArray<'local>| -> Option<Vec<i32>> {
        let len = env.get_array_length(arr).ok()? as usize;
        let mut buf = vec![0i32; len];
        env.get_int_array_region(arr, 0, &mut buf).ok()?;
        Some(buf)
    };

    let (Some(slon), Some(slat), Some(elon), Some(elat), Some(cols)) = (
        read_f64(&start_lons),
        read_f64(&start_lats),
        read_f64(&end_lons),
        read_f64(&end_lats),
        read_i32(&colors_rgb),
    ) else {
        return std::ptr::null_mut();
    };

    let json = geojson::build_azimuth_rays_geojson(&slon, &slat, &elon, &elat, &cols);
    env.new_string(json)
        .map(JString::into_raw)
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_fr_geotower_data_RustNativeEngine_nativeBuildSiteDotsGeoJson<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    lons: JDoubleArray<'local>,
    lats: JDoubleArray<'local>,
    colors_rgb: JIntArray<'local>,
    id_anfrs: JObjectArray<'local>,
) -> jstring {
    let read_f64 = |env: &JNIEnv<'local>, arr: &JDoubleArray<'local>| -> Option<Vec<f64>> {
        let len = env.get_array_length(arr).ok()? as usize;
        let mut buf = vec![0.0f64; len];
        env.get_double_array_region(arr, 0, &mut buf).ok()?;
        Some(buf)
    };
    let read_i32 = |env: &JNIEnv<'local>, arr: &JIntArray<'local>| -> Option<Vec<i32>> {
        let len = env.get_array_length(arr).ok()? as usize;
        let mut buf = vec![0i32; len];
        env.get_int_array_region(arr, 0, &mut buf).ok()?;
        Some(buf)
    };

    let (Some(lon_v), Some(lat_v), Some(col_v)) = (
        read_f64(&env, &lons),
        read_f64(&env, &lats),
        read_i32(&env, &colors_rgb),
    ) else {
        return std::ptr::null_mut();
    };

    let id_len = env.get_array_length(&id_anfrs).unwrap_or(0).max(0) as usize;
    let mut ids = Vec::with_capacity(id_len);
    for i in 0..id_len {
        let Ok(obj) = env.get_object_array_element(&id_anfrs, i as i32) else {
            ids.push(String::new());
            continue;
        };
        let jstr = JString::from(obj);
        let s: String = env.get_string(&jstr).map(Into::into).unwrap_or_default();
        let _ = env.delete_local_ref(jstr);
        ids.push(s);
    }

    let json = geojson::build_site_dots_geojson(&lon_v, &lat_v, &col_v, &ids);
    env.new_string(json)
        .map(JString::into_raw)
        .unwrap_or(std::ptr::null_mut())
}
