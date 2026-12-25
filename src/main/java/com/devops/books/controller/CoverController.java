package com.devops.books.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
public class CoverController {

    @GetMapping(value = "/api/covers", produces = MediaType.TEXT_PLAIN_VALUE)
    public String cover(@RequestParam String name) throws IOException {
        return Files.readString(Path.of("covers/" + name));
    }
}