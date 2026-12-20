package qa.web.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public final class ProductPage extends BasePage {
    private final By title = By.cssSelector(".product_main h1");
    public ProductPage(WebDriver driver) { super(driver); }
    public ProductPage loaded() { visible(title); return this; }
    public String title() { return visible(title).getText(); }
    public String price() { return visible(By.cssSelector(".product_main .price_color")).getText(); }
    public String availability() { return visible(By.cssSelector(".product_main .availability")).getText().trim(); }
    public String upc() { return visible(By.xpath("//th[normalize-space()='UPC']/following-sibling::td")).getText(); }
    public CatalogPage backToCategory() {
        click(By.cssSelector(".breadcrumb li:nth-last-child(2) a"));
        return new CatalogPage(driver);
    }
}
