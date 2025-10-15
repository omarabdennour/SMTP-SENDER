package com.gmail.smtp.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.NoHandlerFoundException;

@ControllerAdvice
public class GlobalExceptionHandler {
    private final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    // Generic Exception
    @ExceptionHandler(Exception.class)
    public String handleException(Exception ex, HttpServletRequest request, Model model) {
        logger.error("Unexpected error at " + request.getRequestURI(), ex);
        model.addAttribute("errorMessage", "Une erreur est survenue. ("+ex.getMessage() +") Merci de réessayer. ");
        model.addAttribute("statusCode", 500);
        return "error";
    }
    // 404 Not Found
    @ExceptionHandler(NoHandlerFoundException.class)
    public String handleNotFound(Exception ex, HttpServletRequest request, Model model) {
        model.addAttribute("errorMessage", "La page demandée n'existe pas.");
        model.addAttribute("statusCode", 404);
        return "error";
    }

    // IllegalArgument, Custom validation, etc.
    @ExceptionHandler(IllegalArgumentException.class)
    public String handleIllegalArgument(Exception ex, HttpServletRequest request, Model model) {
        logger.warn("Invalid argument at " + request.getRequestURI() + ": " + ex.getMessage());
        model.addAttribute("errorMessage", ex.getMessage());
        model.addAttribute("statusCode", 400);
        return "error";
    }

}
