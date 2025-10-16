package com.shine.automation;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.UnreachableBrowserException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class BaseTest {
    public WebDriver driver;
    public Properties prop;
    public Logger log = LogManager.getLogger(this.getClass());

    @BeforeClass
    public void setup() throws IOException {
        WebDriverManager.chromedriver().setup();

        prop = new Properties();
        prop.load(new FileInputStream("config.properties"));

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--disable-notifications");
        options.addArguments("--disable-infobars");
        options.addArguments("--remote-allow-origins=*");
        options.addArguments("--start-maximized");

        // Optional: use a specific Chrome profile for persistent login
        String configuredProfilePath = prop.getProperty("chromeProfileDir", "").trim();
        String configuredProfileName = prop.getProperty("chromeProfileName", "Default").trim();
        boolean profileConfigured = !configuredProfilePath.isEmpty();
        if (profileConfigured) {
            options.addArguments("--user-data-dir=" + configuredProfilePath);
            options.addArguments("--profile-directory=" + configuredProfileName);
        } else {
            // fall back to default user data dir if available; safer to not set if Chrome is open
            String defaultDir = System.getProperty("user.home") + "\\AppData\\Local\\Google\\Chrome\\User Data";
            options.addArguments("--user-data-dir=" + defaultDir);
            options.addArguments("--profile-directory=" + configuredProfileName);
        }

        try {
            driver = new ChromeDriver(options);
        } catch (Exception startupError) {
            // Retry without custom profile if Chrome fails to start (DevToolsActivePort etc.)
            log.warn("Chrome failed with profile settings. Retrying without user profile...", startupError);
            ChromeOptions retry = new ChromeOptions();
            retry.addArguments("--disable-notifications", "--disable-infobars", "--remote-allow-origins=*", "--start-maximized");
            driver = new ChromeDriver(retry);
        }

        driver.manage().window().maximize();
        log.info("Browser launched successfully");
    }

    @AfterClass
    public void tearDown() {
        if (driver != null) {
            driver.quit();
            log.info("Browser closed successfully");
        }
    }
}
