package com.recycleconnect.utils;

import java.io.InputStream;
import java.nio.file.Path;

public interface FileStorageService {
    StoredFile save(String bucket, String originalFilename, String contentType, long size, InputStream data);

    Path resolve(String bucket, String storedFilename);

    void delete(String bucket, String storedFilename);

    record StoredFile(String storedFilename, String originalFilename, String contentType, long size, String provider) {
    }
}
