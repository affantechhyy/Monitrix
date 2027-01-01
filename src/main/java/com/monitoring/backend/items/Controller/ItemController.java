
package com.monitoring.backend.items.Controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.monitoring.backend.items.service.ItemQueryService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/items")
@CrossOrigin(origins = "http://localhost:3000")
public class ItemController {

    private final ItemQueryService itemQueryService;

    public ItemController(ItemQueryService itemQueryService) {
        this.itemQueryService = itemQueryService;
    }

    @GetMapping("/host/{hostId}")
    public List<JsonNode> getItemsByHost(

            @PathVariable String hostId,

            @RequestParam(required = false) String search,

            @RequestParam(required = false) String status,

            @RequestParam(required = false) String type,

            @RequestParam(required = false) String valueType) {

        return itemQueryService.getItems(
                hostId,
                search,
                status,
                type,
                valueType
        );
    }
}

