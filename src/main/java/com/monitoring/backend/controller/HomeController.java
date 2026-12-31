package com.monitoring.backend.controller;

import com.monitoring.backend.dto.HostDTO;
import com.monitoring.backend.dto.TriggerDTO;
import com.monitoring.backend.host.service.HostQueryService;
import com.monitoring.backend.triggers.service.TriggerQueryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
public class HomeController {
    private final HostQueryService hostQueryService;
    private final TriggerQueryService triggerQueryService;

    public HomeController(HostQueryService hostQueryService, TriggerQueryService triggerQueryService) {

        this.hostQueryService = hostQueryService;
        this.triggerQueryService = triggerQueryService;
    }

    //ALL HOST MAPPINGS --AFFAN--
    @GetMapping("/api/hosts")
    public ResponseEntity<List<HostDTO>> getAllHosts() {

    List<HostDTO> hosts = hostQueryService.getAllHosts();

    return ResponseEntity.ok(hosts);
    }

    @GetMapping("/api/hosts/{hostId}")
    public ResponseEntity<List<HostDTO>> getHostById(@PathVariable String hostId) {

        HostDTO host =   hostQueryService.getHostById(hostId);

        return ResponseEntity.ok(Collections.singletonList(host));
    }
    // ALL ITEMS MAPPING

   //ALL TRIGGERS MAPPING --AFFAN--
    @GetMapping("/api/triggers/{hostId}")
    public ResponseEntity<List<TriggerDTO>> getAllTriggers( @PathVariable String hostId) {

        List<TriggerDTO> triggers = triggerQueryService.getTriggersByHostId(hostId);

        return ResponseEntity.ok(triggers);
    }


}
