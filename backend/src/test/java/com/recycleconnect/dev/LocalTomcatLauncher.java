package com.recycleconnect.dev;

import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Local embedded Apache Tomcat 10.1 launcher for development and manual API verification.
 * Production deployments should build `mvn package` and deploy `target/recycleconnect.war` to Tomcat 10.1+.
 */
public class LocalTomcatLauncher {
    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getProperty("server.port", "8080"));
        Tomcat tomcat = new Tomcat();
        tomcat.setPort(port);
        tomcat.getConnector();

        Path tempBase = Files.createTempDirectory("recycleconnect-tomcat-");
        tomcat.setBaseDir(tempBase.toAbsolutePath().toString());

        File webappDir = new File("src/main/webapp");
        Context ctx = tomcat.addWebapp("", webappDir.getAbsolutePath());

        // Ensure classes and @WebServlet / @WebListener annotations in target/classes are scanned
        File classesDir = new File("target/classes");
        var resources = new org.apache.catalina.webresources.StandardRoot(ctx);
        resources.addPreResources(new org.apache.catalina.webresources.DirResourceSet(
                resources, "/WEB-INF/classes", classesDir.getAbsolutePath(), "/"));
        ctx.setResources(resources);

        tomcat.start();
        System.out.println("RecycleConnect embedded Tomcat started on http://localhost:" + port);
        tomcat.getServer().await();
    }
}
