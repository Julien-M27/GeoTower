use serde::Deserialize;
use serde_json::Value;

const BUILDINGS_MAGIC: u32 = 0x4754_4244; // "GTBD"
const EARTH_RADIUS_M: f64 = 6_371_000.0;
const EFFECTIVE_EARTH_RADIUS_M: f64 = (4.0 / 3.0) * EARTH_RADIUS_M;

fn normalize_bearing_deg(deg: f64) -> f64 {
    let mut d = deg % 360.0;
    if d < 0.0 {
        d += 360.0;
    }
    d
}

fn angular_difference_deg(a: f64, b: f64) -> f64 {
    let mut d = (normalize_bearing_deg(a) - normalize_bearing_deg(b)).abs() % 360.0;
    if d > 180.0 {
        d = 360.0 - d;
    }
    d
}

fn horizontal_pattern_db(delta_deg: f64, theta3db_deg: f64, pattern_am_db: f64) -> f64 {
    if theta3db_deg <= 0.0 {
        return 0.0;
    }
    let ratio = delta_deg / theta3db_deg;
    -(12.0 * ratio * ratio).min(pattern_am_db)
}

fn vertical_pattern_db(
    elevation_deg: f64,
    tilt_deg: f64,
    vertical_beamwidth_deg: f64,
    pattern_am_db: f64,
) -> f64 {
    if vertical_beamwidth_deg <= 0.0 {
        return 0.0;
    }
    let off = (elevation_deg + tilt_deg) / vertical_beamwidth_deg;
    -(12.0 * off * off).min(pattern_am_db)
}

fn fresnel_radius_m(d1_m: f64, d2_m: f64, frequency_mhz: i32) -> f64 {
    if frequency_mhz <= 0 || d1_m <= 0.0 || d2_m <= 0.0 {
        return 0.0;
    }
    let d1_km = d1_m / 1000.0;
    let d2_km = d2_m / 1000.0;
    let total_km = d1_km + d2_km;
    let freq_ghz = (frequency_mhz as f64) / 1000.0;
    17.32 * ((d1_km * d2_km) / (freq_ghz * total_km)).sqrt()
}

/// Solves a single antenna viewshed sector over flat terrain ray arrays.
/// Returns `[bearing0, maxVisible0, relGainDb0, ...]` for rays with `maxVisible > 0`.
#[allow(clippy::too_many_arguments)]
pub fn solve_viewshed_sector(
    bearings: &[f64],
    ray_lengths: &[i32],
    distances_flat: &[f64],
    ground_flat: &[f64],
    site_ground_m: f64,
    max_radius_m: f64,
    ant_azimut_deg: f64,
    ant_tx_height_m: f64,
    ant_omni: bool,
    freq_mhz: i32,
    curvature: bool,
    fresnel: bool,
    tilt_deg: f64,
    vertical_beamwidth_deg: f64,
    theta3db_deg: f64,
    pattern_am_db: f64,
    gain_threshold_db: f64,
    receiver_height_m: f64,
) -> Vec<f64> {
    let h_tx = site_ground_m + ant_tx_height_m;
    let mut out = Vec::with_capacity(bearings.len() * 3);
    let mut offset: usize = 0;

    for (ray_idx, &bearing) in bearings.iter().enumerate() {
        let len = ray_lengths.get(ray_idx).copied().unwrap_or(0).max(0) as usize;
        if offset + len > distances_flat.len() || offset + len > ground_flat.len() {
            break;
        }
        let dists = &distances_flat[offset..offset + len];
        let grounds = &ground_flat[offset..offset + len];
        offset += len;

        let delta = angular_difference_deg(bearing, ant_azimut_deg);
        let a_h = if ant_omni {
            0.0
        } else {
            horizontal_pattern_db(delta, theta3db_deg, pattern_am_db)
        };
        if !ant_omni && a_h < gain_threshold_db {
            continue;
        }

        let ray_max_d = dists.last().copied().unwrap_or(max_radius_m);
        let mut alpha_max = f64::NEG_INFINITY;
        let mut max_visible = 0.0;

        for i in 0..len {
            let d = dists[i];
            let g = grounds[i];
            if g.is_nan() {
                break;
            }

            let bulge = if curvature {
                d * d / (2.0 * EFFECTIVE_EARTH_RADIUS_M)
            } else {
                0.0
            };
            let z_target = g + receiver_height_m - bulge;
            let alpha = (z_target - h_tx).atan2(d);
            if alpha < alpha_max {
                break;
            }

            let elevation_deg = alpha.to_degrees();
            if elevation_deg > -tilt_deg {
                let a_v = vertical_pattern_db(
                    elevation_deg,
                    tilt_deg,
                    vertical_beamwidth_deg,
                    pattern_am_db,
                );
                if a_h + a_v < gain_threshold_db {
                    break;
                }
            }

            let d_receiver = ray_max_d - d;
            let fresnel_inflation = if fresnel && freq_mhz > 0 && d_receiver > 0.0 {
                0.6 * fresnel_radius_m(d, d_receiver.max(1.0), freq_mhz)
            } else {
                0.0
            };
            let z_block = (g - bulge) + fresnel_inflation;
            let alpha_block = (z_block - h_tx).atan2(d);
            if alpha_block > alpha_max {
                alpha_max = alpha_block;
            }
            max_visible = d;
        }

        if max_visible > 0.0 {
            out.push(bearing);
            out.push(max_visible);
            out.push(a_h);
        }
    }

    out
}

#[derive(Debug, Deserialize)]
struct BdTopoRoot {
    features: Option<Vec<BdTopoFeature>>,
}

#[derive(Debug, Deserialize)]
struct BdTopoFeature {
    geometry: Option<BdTopoGeometry>,
    properties: Option<serde_json::Map<String, Value>>,
}

#[derive(Debug, Deserialize)]
struct BdTopoGeometry {
    #[serde(rename = "type")]
    geom_type: Option<String>,
    coordinates: Option<Value>,
}

fn opt_f64(props: Option<&serde_json::Map<String, Value>>, key: &str) -> Option<f64> {
    match props?.get(key)? {
        Value::Number(n) => n.as_f64(),
        Value::String(s) => s.trim().parse::<f64>().ok(),
        _ => None,
    }
}

fn parse_ring_coords(ring_val: &Value, out_points: &mut Vec<(f64, f64)>) {
    let Some(arr) = ring_val.as_array() else {
        return;
    };
    out_points.clear();
    out_points.reserve(arr.len());
    for pt in arr {
        let Some(pair) = pt.as_array() else {
            continue;
        };
        if pair.len() < 2 {
            continue;
        }
        let Some(lon) = pair[0].as_f64() else {
            continue;
        };
        let Some(lat) = pair[1].as_f64() else {
            continue;
        };
        out_points.push((lon, lat));
    }
}

/// Parses BD TOPO WFS GeoJSON into a compact binary buffer without allocating a Gson DOM tree in JVM.
pub fn parse_bdtopo_buildings_to_binary(json: &str) -> Result<Vec<u8>, String> {
    let root: BdTopoRoot = serde_json::from_str(json).map_err(|e| format!("JSON parse error: {e}"))?;
    let features = match root.features {
        Some(f) => f,
        None => {
            let mut out = Vec::with_capacity(8);
            out.extend_from_slice(&BUILDINGS_MAGIC.to_le_bytes());
            out.extend_from_slice(&0u32.to_le_bytes());
            return Ok(out);
        }
    };

    let initial_cap = features.len().saturating_mul(128).min(8 * 1024 * 1024);
    let mut body = Vec::with_capacity(initial_cap);
    let mut count: u32 = 0;
    let mut rings_buf: Vec<Vec<(f64, f64)>> = Vec::with_capacity(2);
    let mut pts_tmp: Vec<(f64, f64)> = Vec::with_capacity(16);

    for feat in features {
        let Some(geom) = feat.geometry.as_ref() else {
            continue;
        };
        let Some(gtype) = geom.geom_type.as_deref() else {
            continue;
        };
        let Some(coords) = geom.coordinates.as_ref() else {
            continue;
        };

        rings_buf.clear();
        match gtype {
            "Polygon" => {
                if let Some(poly_arr) = coords.as_array() {
                    if let Some(first_ring) = poly_arr.first() {
                        parse_ring_coords(first_ring, &mut pts_tmp);
                        if !pts_tmp.is_empty() {
                            rings_buf.push(pts_tmp.clone());
                        }
                    }
                }
            }
            "MultiPolygon" => {
                if let Some(mp_arr) = coords.as_array() {
                    for poly in mp_arr {
                        if let Some(poly_arr) = poly.as_array() {
                            if let Some(first_ring) = poly_arr.first() {
                                parse_ring_coords(first_ring, &mut pts_tmp);
                                if !pts_tmp.is_empty() {
                                    rings_buf.push(pts_tmp.clone());
                                }
                            }
                        }
                    }
                }
            }
            _ => continue,
        }

        if rings_buf.is_empty() {
            continue;
        }

        let props = feat.properties.as_ref();
        let roof_max = opt_f64(props, "altitude_maximale_toit");
        let roof_min = opt_f64(props, "altitude_minimale_toit");
        let sol_max = opt_f64(props, "altitude_maximale_sol");
        let height = opt_f64(props, "hauteur");
        let roof_alt = roof_max
            .or(roof_min)
            .or_else(|| sol_max.zip(height).map(|(s, h)| s + h));

        let mut min_lon = f64::MAX;
        let mut min_lat = f64::MAX;
        let mut max_lon = f64::MIN;
        let mut max_lat = f64::MIN;
        for ring in &rings_buf {
            for &(lon, lat) in ring {
                if lon < min_lon { min_lon = lon; }
                if lon > max_lon { max_lon = lon; }
                if lat < min_lat { min_lat = lat; }
                if lat > max_lat { max_lat = lat; }
            }
        }

        body.extend_from_slice(&roof_alt.unwrap_or(f64::NAN).to_le_bytes());
        body.extend_from_slice(&height.unwrap_or(f64::NAN).to_le_bytes());
        body.extend_from_slice(&min_lon.to_le_bytes());
        body.extend_from_slice(&min_lat.to_le_bytes());
        body.extend_from_slice(&max_lon.to_le_bytes());
        body.extend_from_slice(&max_lat.to_le_bytes());
        body.extend_from_slice(&(rings_buf.len() as u32).to_le_bytes());
        for ring in &rings_buf {
            body.extend_from_slice(&(ring.len() as u32).to_le_bytes());
            for &(lon, lat) in ring {
                body.extend_from_slice(&lon.to_le_bytes());
                body.extend_from_slice(&lat.to_le_bytes());
            }
        }
        count += 1;
    }

    let mut out = Vec::with_capacity(8 + body.len());
    out.extend_from_slice(&BUILDINGS_MAGIC.to_le_bytes());
    out.extend_from_slice(&count.to_le_bytes());
    out.extend_from_slice(&body);
    Ok(out)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn viewshed_sector_stops_at_nan_or_obstruction() {
        let bearings = [0.0, 90.0];
        let ray_lengths = [3, 3];
        let distances = [100.0, 200.0, 300.0, 100.0, 200.0, 300.0];
        let ground = [10.0, 10.0, 10.0, 10.0, f64::NAN, 10.0];

        let res = solve_viewshed_sector(
            &bearings,
            &ray_lengths,
            &distances,
            &ground,
            10.0,
            300.0,
            0.0,
            20.0,
            true,
            1800,
            true,
            false,
            5.0,
            10.0,
            65.0,
            30.0,
            -10.0,
            1.5,
        );
        assert_eq!(res.len(), 6);
        assert_eq!(res[0], 0.0);
        assert_eq!(res[1], 300.0);
        assert_eq!(res[3], 90.0);
        assert_eq!(res[4], 100.0);
    }

    #[test]
    fn parses_bdtopo_buildings_polygon() {
        let json = r#"{
            "type": "FeatureCollection",
            "features": [{
                "type": "Feature",
                "geometry": {
                    "type": "Polygon",
                    "coordinates": [[[2.0, 48.0], [2.01, 48.0], [2.01, 48.01], [2.0, 48.0]]]
                },
                "properties": { "hauteur": 12.5, "altitude_maximale_sol": 50.0 }
            }]
        }"#;
        let bin = parse_bdtopo_buildings_to_binary(json).expect("valid");
        assert_eq!(u32::from_le_bytes(bin[0..4].try_into().unwrap()), BUILDINGS_MAGIC);
        assert_eq!(u32::from_le_bytes(bin[4..8].try_into().unwrap()), 1);
        let roof = f64::from_le_bytes(bin[8..16].try_into().unwrap());
        assert!((roof - 62.5).abs() < 1e-9);
    }
}
