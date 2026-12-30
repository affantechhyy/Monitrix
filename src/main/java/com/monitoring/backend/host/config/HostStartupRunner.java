package com.monitoring.backend.host.config;

import com.monitoring.backend.host.model.HostDefinition;
import com.monitoring.backend.host.service.HostSyncService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.core.annotation.Order;

import java.util.List;

@Component
@Order(1)
public class HostStartupRunner implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(HostStartupRunner.class);

    private final HostXmlLoader hostXmlLoader;
    private final HostSyncService hostSyncService;

    @Value("${monitoring.host-sync.enabled:false}")
    private boolean syncEnabled;

    @Value("${monitoring.host-sync.dry-run:true}")
    private boolean dryRun;

    public HostStartupRunner(
            HostXmlLoader hostXmlLoader,
            HostSyncService hostSyncService) {

        this.hostXmlLoader = hostXmlLoader;
        this.hostSyncService = hostSyncService;
    }

    @Override
    public void run(ApplicationArguments args) {

        log.info("========== HOST CONFIGURATION STARTED ==========");

        // Always read and validate XML on startup
        List<HostDefinition> hosts = hostXmlLoader.loadHosts();

        log.info( "Successfully loaded {} host definitions from XML.",
                hosts.size());

        if (!syncEnabled) {

            log.info( "Zabbix host synchronisation is disabled. " + "XML validation completed only.");

            return;
        }

        log.info("Starting Zabbix host synchronisation...");
        log.info("Dry run mode: {}", dryRun);

        hostSyncService.synchronizeHosts(hosts, dryRun);

        log.info("========== HOST CONFIGURATION COMPLETED ==========");
    }
}
