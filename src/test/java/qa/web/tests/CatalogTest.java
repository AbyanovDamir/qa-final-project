package qa.web.tests;

import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import qa.support.BaseUiTest;
import qa.support.DriverFactory;
import qa.web.pages.CatalogPage;
import qa.web.pages.ProductPage;
import java.util.List;

public final class CatalogTest extends BaseUiTest {
    @BeforeMethod public void setUp() { driver = DriverFactory.web(); }

    @Test(description = "Каталог содержит 20 карточек и корректные цены")
    public void catalogDisplaysBooksAndPrices() {
        CatalogPage catalog = new CatalogPage(driver).open();
        Assert.assertEquals(catalog.heading(), "All products");
        Assert.assertEquals(catalog.count(), 20);
        Assert.assertTrue(catalog.allPricesValid(), "Every card must have a GBP price");
    }
    @DataProvider public Object[][] categories() { return new Object[][]{{"Travel", 2, 11}, {"Poetry", 23, 19}}; }

    @Test(dataProvider = "categories", description = "Фильтрация каталога по категории")
    public void categoryNavigationFiltersBooks(String category, int categoryId, int count) {
        CatalogPage catalog = new CatalogPage(driver).open().category(category);
        Assert.assertEquals(catalog.heading(), category);
        Assert.assertTrue(catalog.url().contains(category.toLowerCase() + "_" + categoryId));
        Assert.assertEquals(catalog.count(), count);
    }
    @Test(description = "Открытие карточки сохраняет выбранное название")
    public void bookDetailsMatchSelectedBook() {
        CatalogPage catalog = new CatalogPage(driver).open();
        String expected = catalog.firstTitle();
        ProductPage book = catalog.openFirstBook();
        Assert.assertEquals(book.title(), expected);
        Assert.assertTrue(book.price().matches("£\\d+\\.\\d{2}"));
        Assert.assertTrue(book.availability().startsWith("In stock"));
        Assert.assertFalse(book.upc().isBlank(), "Product must have a UPC");
    }
    @Test(description = "Навигационная цепочка возвращает в категорию")
    public void breadcrumbReturnsToCategory() {
        CatalogPage category = new CatalogPage(driver).open().category("Travel");
        List<String> expected = category.titles();
        CatalogPage returned = category.openFirstBook().backToCategory();
        Assert.assertEquals(returned.heading(), "Travel");
        Assert.assertEquals(returned.titles(), expected);
    }
    @Test(description = "Переход на следующую страницу меняет набор книг")
    public void paginationLoadsNextBooks() {
        CatalogPage catalog = new CatalogPage(driver).open();
        List<String> first = catalog.titles();
        catalog.nextPage();
        Assert.assertTrue(catalog.url().endsWith("/catalogue/page-2.html"));
        Assert.assertEquals(catalog.pageIndicator(), "Page 2 of 50");
        Assert.assertEquals(catalog.count(), 20);
        Assert.assertTrue(catalog.titles().stream().noneMatch(first::contains));
    }
}
