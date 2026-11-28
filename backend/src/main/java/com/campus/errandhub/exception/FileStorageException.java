package com.campus.errandhub.exception;

/**
 * Thrown when a text file cannot be created, read, backed up or replaced.
 * The original file is never left half-written because FileManager writes to a
 * temporary file first.
 */
public class FileStorageException extends CampusHubException {

    public FileStorageException(String message) {
        super(message);
    }

    public FileStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
