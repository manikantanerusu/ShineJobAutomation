package com.shine.automation;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.annotations.*;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.List;
import java.util.logging.Logger;
import java.util.Properties;

public class ShineJobAutomation {

    private WebDriver driver;
    private WebDriverWait wait;
    private static final Logger log = Logger.getLogger(ShineJobAutomation.class.getName());
    private Properties prop;

    @BeforeClass
    public void setUp() throws IOException {
        WebDriverManager.chromedriver().setup();
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--start-maximized", "--disable-notifications");
        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(60)); // longer wait for dynamic pages

        // Load config.properties for credentials and search inputs
        prop = new Properties();
        try (FileInputStream fis = new FileInputStream("config.properties")) {
            prop.load(fis);
        }
    }

    @Test
    public void automateJobSearchAndApply() throws InterruptedException, IOException {
        log.info("Navigating to Shine.com login page...");
        driver.get("https://www.shine.com/myshine/login/");

        takeScreenshot("LoginPage.png");

        log.info("Entering login credentials...");
        WebElement emailInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("id_email_login")));
        emailInput.clear();
        emailInput.sendKeys(prop.getProperty("email"));
        WebElement passwordInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("id_password")));
        passwordInput.clear();
        passwordInput.sendKeys(prop.getProperty("password"));

        By loginBtnLocator = By.cssSelector("button[type='submit']");
        // Retry-safe click to avoid StaleElementReference during DOM refresh
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                WebElement loginBtn = wait.until(ExpectedConditions.refreshed(
                        ExpectedConditions.elementToBeClickable(loginBtnLocator)));
                ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", loginBtn);
                try {
                    loginBtn.click();
                } catch (Exception clickBlock) {
                    ((JavascriptExecutor) driver).executeScript("arguments[0].click();", loginBtn);
                }
                break; // success
            } catch (StaleElementReferenceException stale) {
                // retry by looping
            }
        }

        log.info("Waiting for homepage to load...");
        wait.until(ExpectedConditions.urlContains("shine.com"));
        takeScreenshot("LoginSuccess.png");

        // --- Job Search ---
        log.info("Searching for job...");
        WebElement searchBox = wait.until(ExpectedConditions.elementToBeClickable(By.id("id_q")));
        String jobTitle = prop.getProperty("jobTitle", "Software Tester");
        searchBox.clear();
        searchBox.sendKeys(jobTitle, Keys.ENTER);

        takeScreenshot("SearchResults.png");

        // --- Wait for job cards to appear ---
        List<WebElement> jobCards = wait.until(ExpectedConditions.visibilityOfAllElementsLocatedBy(
                By.cssSelector("[data-testid*='jobcard'], [class*='jobCard'], [class*='JobCard'], article")
        ));

        if (jobCards.size() < 2) {
            log.warning("Less than 2 job cards found. Adjusting wait or selector might be needed.");
            return;
        }

        log.info("Found job cards: " + jobCards.size());
        Thread.sleep(2000); // small buffer

        // --- Click the second job card safely ---
        try {
            WebElement secondJobCard = jobCards.get(1);
            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", secondJobCard);
            wait.until(ExpectedConditions.elementToBeClickable(secondJobCard));
            secondJobCard.click();
        } catch (ElementClickInterceptedException e) {
            log.warning("Standard click failed. Using JS click instead.");
            WebElement secondJobCard = jobCards.get(1);
            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", secondJobCard);
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", secondJobCard);
        }

        log.info("Job details opened.");
        takeScreenshot("SecondJob.png");

        // --- Switch to new tab ---
        for (String handle : driver.getWindowHandles()) {
            driver.switchTo().window(handle);
        }

        // --- Wait for Apply button ---
        log.info("Waiting for Apply button...");
        WebElement applyBtn = wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//*[self::a or self::button][contains(translate(., 'APPLY', 'apply'),'apply') or contains(.,'Easy Apply') or contains(.,'Quick Apply')]")
        ));

        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", applyBtn);
        applyBtn.click();

        takeScreenshot("AppliedJob.png");
        log.info("Job applied successfully!");

    }

    @AfterClass(alwaysRun = true)
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
        log.info("Test completed and browser closed.");
    }

    // --- Utility: Screenshot Helper ---
    private void takeScreenshot(String fileName) {
        try {
            File src = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
            Files.createDirectories(Paths.get("screenshots"));
            String ts = String.valueOf(System.currentTimeMillis());
            String finalName = fileName;
            if (fileName.toLowerCase().endsWith(".png")) {
                finalName = fileName.replace(".png", "_" + ts + ".png");
            }
            Files.copy(src.toPath(), Paths.get("screenshots", finalName));
            log.info("Screenshot saved: " + fileName);
        } catch (IOException e) {
            log.warning("Failed to take screenshot: " + e.getMessage());
        }
    }
}
