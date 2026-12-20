package qa.mobile.pages;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import java.util.List;

public final class MainScreen extends BaseScreen {
    private final By search = id("search_container");
    private final By skip = id("fragment_onboarding_skip_button");
    public MainScreen(AndroidDriver driver) { super(driver); }
    public MainScreen ready() {
        wait.until(d -> {
            List<WebElement> buttons = d.findElements(skip);
            if (!buttons.isEmpty() && buttons.get(0).isDisplayed()) {
                buttons.get(0).click();
                return false;
            }
            return d.findElements(search).stream().anyMatch(WebElement::isDisplayed);
        });
        return this;
    }
    public boolean searchIsVisible() { return visible(search).isDisplayed(); }
    public SearchScreen search(String query) {
        tap(search);
        return new SearchScreen(driver).type(query);
    }
}
