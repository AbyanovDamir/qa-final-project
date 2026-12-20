package qa.support;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import java.net.URI;
import java.time.Duration;

public final class DriverFactory {
    private DriverFactory() { }
    public static WebDriver web() {
        ChromeOptions options = new ChromeOptions();
        if (Boolean.parseBoolean(Config.get("web.headless"))) options.addArguments("--headless=new");
        options.addArguments("--window-size=1440,1000", "--disable-dev-shm-usage");
        if (!Config.get("web.chromeBinary").isBlank()) options.setBinary(Config.get("web.chromeBinary"));
        WebDriver driver = new ChromeDriver(options); // Selenium Manager resolves the matching driver.
        driver.manage().timeouts().implicitlyWait(Duration.ZERO);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(60));
        return driver;
    }
    public static AndroidDriver android() throws Exception {
        UiAutomator2Options options = new UiAutomator2Options()
            .setUdid(Config.get("mobile.udid")).setDeviceName("QA Android")
            .setAppPackage(Config.get("mobile.appPackage"))
            .setAppActivity(Config.get("mobile.appActivity"))
            .setNoReset(false).setAutoGrantPermissions(true)
            .setAppWaitDuration(Duration.ofSeconds(90))
            .setNewCommandTimeout(Duration.ofSeconds(180));
        options.setCapability("appium:language", "en");
        options.setCapability("appium:locale", "US");
        options.setCapability("appium:adbExecTimeout", 90000);
        options.setCapability("appium:disableWindowAnimation", true);
        options.setCapability("appium:settings[waitForIdleTimeout]", 1000);
        options.setCapability("appium:uiautomator2ServerInstallTimeout", 120000);
        options.setCapability("appium:uiautomator2ServerLaunchTimeout", 120000);
        AndroidDriver driver = new AndroidDriver(URI.create(Config.get("mobile.serverUrl")).toURL(), options);
        driver.manage().timeouts().implicitlyWait(Duration.ZERO);
        return driver;
    }
}
