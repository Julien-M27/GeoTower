use serde::Deserialize;
use serde_json::Value;

const MAGIC: u32 = 0x4754_4853; // "GTHS"

#[derive(Debug, Deserialize)]
struct GeoJsonRoot {
    features: Option<Vec<GeoJsonFeature>>,
    metadata: Option<GeoJsonMetadata>,
}

#[derive(Debug, Deserialize)]
struct GeoJsonMetadata {
    generated_at: Option<Value>,
}

#[derive(Debug, Deserialize)]
struct GeoJsonFeature {
    geometry: Option<GeoJsonGeometry>,
    properties: Option<serde_json::Map<String, Value>>,
}

#[derive(Debug, Deserialize)]
struct GeoJsonGeometry {
    #[serde(rename = "type")]
    geom_type: Option<Value>,
    coordinates: Option<Vec<Value>>,
}

fn value_to_opt_trimmed_string(val: Option<&Value>) -> Option<String> {
    let v = val?;
    let raw = match v {
        Value::Null => return None,
        Value::String(s) => s.as_str().trim().to_string(),
        Value::Number(n) => n.to_string(),
        Value::Bool(b) => b.to_string(),
        _ => return None,
    };
    if raw.is_empty() {
        None
    } else {
        Some(raw)
    }
}

fn value_to_string_or_empty(val: Option<&Value>) -> String {
    value_to_opt_trimmed_string(val).unwrap_or_default()
}

fn value_to_f64_or_zero(val: Option<&Value>) -> f64 {
    match val {
        Some(Value::Number(n)) => n.as_f64().unwrap_or(0.0),
        Some(Value::String(s)) => s.trim().parse::<f64>().unwrap_or(0.0),
        _ => 0.0,
    }
}

fn value_to_i32_or_zero(val: Option<&Value>) -> i32 {
    match val {
        Some(Value::Number(n)) => n.as_i64().map(|x| x as i32).or_else(|| n.as_f64().map(|x| x as i32)).unwrap_or(0),
        Some(Value::String(s)) => s.trim().parse::<i32>().unwrap_or(0),
        Some(Value::Bool(b)) => i32::from(*b),
        _ => 0,
    }
}

fn write_opt_str(out: &mut Vec<u8>, s: Option<&str>) {
    match s {
        None => out.extend_from_slice(&(-1i32).to_le_bytes()),
        Some(text) => {
            let bytes = text.as_bytes();
            out.extend_from_slice(&(bytes.len() as i32).to_le_bytes());
            out.extend_from_slice(bytes);
        }
    }
}

fn write_req_str(out: &mut Vec<u8>, s: &str) {
    let bytes = s.as_bytes();
    out.extend_from_slice(&(bytes.len() as i32).to_le_bytes());
    out.extend_from_slice(bytes);
}

/// Parses a `sites_hs.geojson` payload into a compact little-endian binary buffer
/// so Kotlin/JVM avoids building a massive `org.json.JSONObject` DOM tree in heap.
pub fn parse_sites_hs_geojson_to_binary(json: &str) -> Result<Vec<u8>, String> {
    let root: GeoJsonRoot = serde_json::from_str(json).map_err(|e| format!("JSON parse error: {e}"))?;
    let features = match root.features {
        Some(f) => f,
        None => {
            let mut out = Vec::with_capacity(12);
            out.extend_from_slice(&MAGIC.to_le_bytes());
            write_opt_str(&mut out, None);
            out.extend_from_slice(&0u32.to_le_bytes());
            return Ok(out);
        }
    };

    let generated_at = root
        .metadata
        .as_ref()
        .and_then(|m| value_to_opt_trimmed_string(m.generated_at.as_ref()));

    let initial_cap = features.len().saturating_mul(160).min(8 * 1024 * 1024);
    let mut body = Vec::with_capacity(initial_cap);
    let mut count: u32 = 0;

    for feat in features {
        let props = feat.properties.as_ref();
        let raw_operateur = value_to_string_or_empty(props.and_then(|p| p.get("operateur")));
        if raw_operateur.is_empty() {
            continue;
        }
        let station_anfr = value_to_string_or_empty(props.and_then(|p| p.get("station_anfr")));

        let (geom_type, lon, lat) = match feat.geometry.as_ref() {
            Some(g) => {
                let gt = value_to_opt_trimmed_string(g.geom_type.as_ref());
                let (lon, lat) = match g.coordinates.as_ref() {
                    Some(coords) => (
                        value_to_f64_or_zero(coords.first()),
                        value_to_f64_or_zero(coords.get(1)),
                    ),
                    None => (0.0, 0.0),
                };
                (gt, lon, lat)
            }
            None => (None, 0.0, 0.0),
        };

        let propre = value_to_i32_or_zero(props.and_then(|p| p.get("propre")));

        body.extend_from_slice(&lat.to_le_bytes());
        body.extend_from_slice(&lon.to_le_bytes());
        body.extend_from_slice(&propre.to_le_bytes());

        write_req_str(&mut body, &station_anfr);
        write_req_str(&mut body, &raw_operateur);
        write_opt_str(&mut body, geom_type.as_deref());

        let opt_keys = [
            "departement",
            "code_postal",
            "code_insee",
            "commune",
            "voix2g",
            "voix3g",
            "voix4g",
            "voix5g",
            "data2g",
            "data3g",
            "data4g",
            "data5g",
            "voix",
            "data",
            "raison",
            "detail",
            "debut_voix",
            "fin_voix",
            "debut_data",
            "fin_data",
            "debut",
            "fin",
        ];
        for key in opt_keys {
            let val = value_to_opt_trimmed_string(props.and_then(|p| p.get(key)));
            write_opt_str(&mut body, val.as_deref());
        }

        count += 1;
    }

    let mut out = Vec::with_capacity(16 + body.len());
    out.extend_from_slice(&MAGIC.to_le_bytes());
    write_opt_str(&mut out, generated_at.as_deref());
    out.extend_from_slice(&count.to_le_bytes());
    out.extend_from_slice(&body);
    Ok(out)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parses_sites_hs_geojson_and_skips_missing_operator() {
        let json = r#"{
            "type": "FeatureCollection",
            "metadata": { "generated_at": "2026-10-01T10:00:00Z" },
            "features": [
                {
                    "type": "Feature",
                    "geometry": { "type": "Point", "coordinates": [2.35, 48.85] },
                    "properties": {
                        "station_anfr": "0750001",
                        "operateur": "ORANGE",
                        "commune": "Paris",
                        "propre": 1,
                        "voix4g": "HS"
                    }
                },
                {
                    "type": "Feature",
                    "geometry": { "type": "Point", "coordinates": [1.0, 45.0] },
                    "properties": { "station_anfr": "999", "operateur": "   " }
                }
            ]
        }"#;

        let bin = parse_sites_hs_geojson_to_binary(json).expect("should parse");
        assert_eq!(u32::from_le_bytes(bin[0..4].try_into().unwrap()), MAGIC);
        let gen_len = i32::from_le_bytes(bin[4..8].try_into().unwrap()) as usize;
        assert_eq!(&bin[8..8 + gen_len], b"2026-10-01T10:00:00Z");
        let count_off = 8 + gen_len;
        assert_eq!(u32::from_le_bytes(bin[count_off..count_off + 4].try_into().unwrap()), 1);
    }
}
