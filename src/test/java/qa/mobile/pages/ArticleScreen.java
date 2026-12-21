package qa.mobile.pages;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;

public final class ArticleScreen extends BaseScreen {
    public ArticleScreen(AndroidDriver driver) { super(driver); }
    public String heading() {
        // The article header is the first text node in the content WebView.
        // Older Android WebViews do not expose the HTML resource IDs to UiAutomator2.
        // Read the displayed heading independently of the title expected by the test.
        return visible(By.xpath("(//*[@resource-id='org.wikipedia:id/page_contents_container']//android.webkit.WebView//android.widget.TextView[normalize-space(@text)!=''])[1]")).getText();
    }
    public boolean contentIsVisible() { return visible(By.className("android.webkit.WebView")).isDisplayed(); }
}
