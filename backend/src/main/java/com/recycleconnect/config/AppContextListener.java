package com.recycleconnect.config;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;

@WebListener
public class AppContextListener implements ServletContextListener {
    private static final Logger log = LoggerFactory.getLogger(AppContextListener.class);

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        if (sce.getServletContext().getAttribute(ServiceRegistry.CONTEXT_ATTR) != null) {
            return;
        }
        AppConfig config = new AppConfig();
        DataSource dataSource = DataSourceProvider.createDataSource(config);
        new DatabaseMigrator(dataSource).migrate();

        ServiceRegistry registry = new ServiceRegistry(config, dataSource);
        DevDataSeeder.bootstrapAdminIfConfigured(registry);
        DevDataSeeder.seedDevelopmentDemoDataIfEnabled(registry);

        sce.getServletContext().setAttribute(ServiceRegistry.CONTEXT_ATTR, registry);
        log.info("RecycleConnect backend initialized successfully");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        Object attr = sce.getServletContext().getAttribute(ServiceRegistry.CONTEXT_ATTR);
        if (attr instanceof ServiceRegistry registry) {
            registry.close();
            log.info("RecycleConnect backend shut down cleanly");
        }
    }
}
