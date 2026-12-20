package qa.mobile.pages;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;

public final class ArticleScreen extends BaseScreen {
    public ArticleScreen(AndroidDriver driver) { super(driver); }
    public String heading() {
        // Read the actual title next to the description, rather than searching the body for expected text.
        return visible(By.xpath("//*[@resource-id='pcs-edit-section-title-description']/preceding-sibling::android.widget.TextView[1]")).getText();
    }
    public boolean contentIsVisible() { return visible(By.className("android.webkit.WebView")).isDisplayed(); }
}
