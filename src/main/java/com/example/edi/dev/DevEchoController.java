package com.example.edi.dev;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class DevEchoController {
    @PostMapping("/devecho")
    public ResponseEntity<Object> echo(@RequestBody Object body) {
        // Local no-op echo endpoint for demonstration when enabled
        return ResponseEntity.ok(body);
    }
}

