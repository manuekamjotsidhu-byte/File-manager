use jni::objects::{JClass, JString};
use jni::sys::{jboolean, jlong, jstring, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;
use std::fs;
use std::path::Path;

#[no_mangle]
pub extern "system" fn Java_com_corefiles_app_data_NativeCore_rustEngineVersion(
    env: JNIEnv,
    _class: JClass,
) -> jstring {
    env.new_string("rust-core 0.1 (arm64)")
        .expect("Failed to create jstring")
        .into_raw()
}

#[no_mangle]
pub extern "system" fn Java_com_corefiles_app_data_NativeCore_fastCopy(
    mut env: JNIEnv,
    _class: JClass,
    src: JString,
    dst: JString,
) -> jboolean {
    let Ok(src_str): Result<String, _> = env.get_string(&src).map(Into::into) else {
        return JNI_FALSE;
    };
    let Ok(dst_str): Result<String, _> = env.get_string(&dst).map(Into::into) else {
        return JNI_FALSE;
    };
    let dst_path = Path::new(&dst_str);
    if let Some(parent) = dst_path.parent() {
        let _ = fs::create_dir_all(parent);
    }
    match fs::copy(&src_str, dst_path) {
        Ok(_) => JNI_TRUE,
        Err(_) => JNI_FALSE,
    }
}

#[no_mangle]
pub extern "system" fn Java_com_corefiles_app_data_NativeCore_dirSize(
    mut env: JNIEnv,
    _class: JClass,
    path: JString,
) -> jlong {
    let Ok(path_str): Result<String, _> = env.get_string(&path).map(Into::into) else {
        return 0;
    };
    fn walk(p: &Path, depth: u8, visited: &mut u32) -> u64 {
        if depth > 4 || *visited > 3000 {
            return 0;
        }
        let Ok(entries) = fs::read_dir(p) else {
            return 0;
        };
        let mut total = 0u64;
        for entry in entries.flatten() {
            if *visited > 3000 {
                break;
            }
            *visited += 1;
            if let Ok(meta) = entry.metadata() {
                if meta.is_file() {
                    total += meta.len();
                } else if meta.is_dir() {
                    total += walk(&entry.path(), depth + 1, visited);
                }
            }
        }
        total
    }
    let mut visited = 0u32;
    walk(Path::new(&path_str), 0, &mut visited) as jlong
}
