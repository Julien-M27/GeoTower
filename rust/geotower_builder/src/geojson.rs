use std::fmt::Write;

/// Builds a compact GeoJSON FeatureCollection string for zoomed-out azimuth ray LineStrings.
/// Input arrays have one entry per ray.
pub fn build_azimuth_rays_geojson(
    start_lons: &[f64],
    start_lats: &[f64],
    end_lons: &[f64],
    end_lats: &[f64],
    colors_rgb: &[i32],
) -> String {
    let n = start_lons
        .len()
        .min(start_lats.len())
        .min(end_lons.len())
        .min(end_lats.len())
        .min(colors_rgb.len());

    let mut out = String::with_capacity(64 + n * 140);
    out.push_str(r#"{"type":"FeatureCollection","features":["#);

    let mut first = true;
    for i in 0..n {
        let slon = start_lons[i];
        let slat = start_lats[i];
        let elon = end_lons[i];
        let elat = end_lats[i];
        if !slon.is_finite() || !slat.is_finite() || !elon.is_finite() || !elat.is_finite() {
            continue;
        }
        if !first {
            out.push(',');
        }
        first = false;
        let rgb = colors_rgb[i] & 0x00FF_FFFF;
        let _ = write!(
            out,
            r##"{{"type":"Feature","geometry":{{"type":"LineString","coordinates":[[{slon:.6},{slat:.6}],[{elon:.6},{elat:.6}]]}},"properties":{{"color":"#{rgb:06X}"}}}}"##
        );
    }

    out.push_str("]}");
    out
}

fn push_json_escaped(out: &mut String, s: &str) {
    out.push('"');
    for ch in s.chars() {
        match ch {
            '"' => out.push_str(r#"\""#),
            '\\' => out.push_str(r#"\\"#),
            '\n' => out.push_str(r#"\n"#),
            '\r' => out.push_str(r#"\r"#),
            '\t' => out.push_str(r#"\t"#),
            c if (c as u32) < 0x20 => {
                let _ = write!(out, "\\u{:04x}", c as u32);
            }
            c => out.push(c),
        }
    }
    out.push('"');
}

/// Builds a compact GeoJSON FeatureCollection string for zoomed-out site dots.
pub fn build_site_dots_geojson(
    lons: &[f64],
    lats: &[f64],
    colors_rgb: &[i32],
    id_anfrs: &[String],
) -> String {
    let n = lons
        .len()
        .min(lats.len())
        .min(colors_rgb.len())
        .min(id_anfrs.len());

    let mut out = String::with_capacity(64 + n * 130);
    out.push_str(r#"{"type":"FeatureCollection","features":["#);

    let mut first = true;
    for i in 0..n {
        let lon = lons[i];
        let lat = lats[i];
        if !lon.is_finite() || !lat.is_finite() {
            continue;
        }
        if !first {
            out.push(',');
        }
        first = false;
        let rgb = colors_rgb[i] & 0x00FF_FFFF;
        let _ = write!(
            out,
            r##"{{"type":"Feature","geometry":{{"type":"Point","coordinates":[{lon:.6},{lat:.6}]}},"properties":{{"color":"#{rgb:06X}","idAnfr":"##
        );
        push_json_escaped(&mut out, &id_anfrs[i]);
        out.push_str(r#","isCluster":false}}"#);
    }

    out.push_str("]}");
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn builds_valid_rays_and_dots_geojson() {
        let rays = build_azimuth_rays_geojson(&[2.35], &[48.85], &[2.36], &[48.86], &[0xFF1122]);
        let v: serde_json::Value = serde_json::from_str(&rays).expect("valid rays json");
        assert_eq!(v["features"][0]["properties"]["color"], "#FF1122");

        let dots = build_site_dots_geojson(&[2.35], &[48.85], &[0x00AA55], &["ANFR\"1".to_string()]);
        let d: serde_json::Value = serde_json::from_str(&dots).expect("valid dots json");
        assert_eq!(d["features"][0]["properties"]["idAnfr"], "ANFR\"1");
        assert_eq!(d["features"][0]["properties"]["isCluster"], false);
    }
}
