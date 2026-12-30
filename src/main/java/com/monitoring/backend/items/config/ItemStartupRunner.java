
package com.monitoring.backend.items.config;

import com.monitoring.backend.items.model.ItemDefinition;
import com.monitoring.backend.items.service.ItemSyncService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(2)
public class ItemStartupRunner implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(ItemStartupRunner.class);

    private final ItemXmlLoader itemXmlLoader;
    private final ItemSyncService itemSyncService;

    @Value("${monitoring.item-sync.enabled:false}")
    private boolean syncEnabled;

    @Value("${monitoring.item-sync.dry-run:true}")
    private boolean dryRun;

    public ItemStartupRunner(
            ItemXmlLoader itemXmlLoader,
            ItemSyncService itemSyncService) {

        this.itemXmlLoader = itemXmlLoader;
        this.itemSyncService = itemSyncService;
    }

    @Override
    public void run(ApplicationArguments args) {

        log.info("========== ITEM CONFIGURATION STARTED ==========");

        List<ItemDefinition> items =
                itemXmlLoader.loadItems();

        log.info(
                "Successfully loaded {} item definitions from XML.",
                items.size()
        );

        if (!syncEnabled) {

            log.info(
                    "Zabbix item synchronisation is disabled. XML validation completed only."
            );

            return;
        }

        log.info("Starting Zabbix item synchronisation...");
        log.info("Dry run mode: {}", dryRun);

        itemSyncService.synchronizeItems(items, dryRun);

        log.info("========== ITEM CONFIGURATION COMPLETED ==========");
    }
}

