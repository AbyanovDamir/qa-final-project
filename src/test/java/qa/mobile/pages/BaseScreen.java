package qa.mobile.pages;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import qa.support.Config;

public abstract class BaseScreen {
    protected final AndroidDriver driver;
    protected final WebDriverWait wait;
    protected BaseScreen(AndroidDriver driver) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Config.timeout("mobile.timeout"));
        wait.ignoring(StaleElementReferenceException.class);
    }
    protected WebElement visible(By locator) {
        return wait.until(d -> {
            // The pinned app may show a remotely enabled games introduction on first use.
            for (WebElement close : d.findElements(id("closeButton"))) {
                if (close.isDisplayed()) { close.click(); return null; }
            }
            return ExpectedConditions.visibilityOfElementLocated(locator).apply(d);
        });
    }
    protected void tap(By locator) { wait.until(ExpectedConditions.elementToBeClickable(locator)).click(); }
    protected static By id(String name) { return By.id("org.wikipedia:id/" + name); }
}
