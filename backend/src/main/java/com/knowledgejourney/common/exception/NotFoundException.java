package com.knowledgejourney.common.exception;

import org.springframework.http.HttpStatus;

public class NotFoundException extends AppException {

    public NotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }

    public NotFoundException(String entity, Object id) {
        super(HttpStatus.NOT_FOUND, entity + " with id " + id + " was not found");
    }
}
