package com.spring.documentai.exception;


import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
public class DocumentProcessingException extends RuntimeException {
    public DocumentProcessingException(String message) {
        super(message);
    }

    public DocumentProcessingException(){
        super("Error in processing documents !!");
    }

    public  DocumentProcessingException(String message, Throwable ex){
        super(message,ex);
    }
}
