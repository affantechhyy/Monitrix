package com.monitoring.backend.controller;

import com.monitoring.backend.dto.HostDTO;
import com.monitoring.backend.host.service.HostQueryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class HomeController {
    private final HostQueryService hostQueryService;

    public HomeController(HostQueryService hostQueryService) {
        this.hostQueryService = hostQueryService;
    }
    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of(
                "status", "UP",
                "application", "Monitoring Backend"
        );

    }
//    @GetMapping("/api/hosts")
//    public Map<String, String> getHosts() {
//        return Map.of(
//                "status", "hitted",
//                "application", "hitting api"
//        );

//    }
    @GetMapping
    @RequestMapping("/api/hosts")
    public ResponseEntity<List<HostDTO>> getAllHosts() {

    List<HostDTO> hosts = hostQueryService.getAllHosts();

    return ResponseEntity.ok(hosts);
    }

    @GetMapping("/api/items/host/{hostId}")
    public Map<String, String> temp() {
        return Map.of(
                "status", "hitted",
                "application", "hitting api"
        );
    }

}
