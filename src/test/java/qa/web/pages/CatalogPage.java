package qa.web.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import qa.support.Config;
import java.util.List;
import java.util.stream.Collectors;

public final class CatalogPage extends BasePage {
    private final By heading = By.cssSelector(".page-header h1");
    private final By cards = By.cssSelector("article.product_pod");
    private final By bookLinks = By.cssSelector("article.product_pod h3 a");
    private final By next = By.cssSelector("li.next a");
    public CatalogPage(WebDriver driver) { super(driver); }
    public CatalogPage open() { driver.get(Config.get("web.baseUrl")); return loaded(); }
    private CatalogPage loaded() { visible(heading); visible(cards); return this; }
    public String heading() { return visible(heading).getText(); }
    public int count() { visible(cards); return driver.findElements(cards).size(); }
    public String firstTitle() { return visible(bookLinks).getAttribute("title"); }
    public List<String> titles() {
        visible(bookLinks);
        return driver.findElements(bookLinks).stream().map(e -> e.getAttribute("title")).collect(Collectors.toList());
    }
    public boolean allPricesValid() {
        visible(cards);
        List<WebElement> prices = driver.findElements(By.cssSelector("article.product_pod .price_color"));
        return prices.size() == count() && prices.stream().allMatch(e -> e.getText().matches("£\\d+\\.\\d{2}"));
    }
    public CatalogPage category(String name) {
        String oldUrl = url();
        click(By.xpath("//div[contains(@class,'side_categories')]//a[normalize-space()='" + name + "']"));
        wait.until(ExpectedConditions.not(ExpectedConditions.urlToBe(oldUrl)));
        return loaded();
    }
    public ProductPage openFirstBook() { click(bookLinks); return new ProductPage(driver).loaded(); }
    public CatalogPage nextPage() {
        String oldUrl = url();
        click(next);
        wait.until(ExpectedConditions.not(ExpectedConditions.urlToBe(oldUrl)));
        return loaded();
    }
    public String pageIndicator() { return visible(By.cssSelector("li.current")).getText().replaceAll("\\s+", " ").trim(); }
}
