package qa.mobile.pages;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

public final class SearchScreen extends BaseScreen {
    private final By input = id("search_src_text");
    public SearchScreen(AndroidDriver driver) { super(driver); }
    public SearchScreen type(String query) {
        WebElement field = visible(input);
        field.clear();
        field.sendKeys(query);
        return this;
    }
    private By result(String title) {
        // Scope to result title; identical strings elsewhere are not article results.
        return By.xpath("//*[@resource-id='org.wikipedia:id/page_list_item_title' and @text='" + title + "']");
    }
    public String resultTitle(String expected) { return visible(result(expected)).getText(); }
    public String query() { return visible(input).getText(); }
    public ArticleScreen openResult(String title) {
        tap(result(title));
        return new ArticleScreen(driver);
    }
}
