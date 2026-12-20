package qa.mobile.tests;

import io.appium.java_client.android.AndroidDriver;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import qa.support.BaseUiTest;
import qa.support.DriverFactory;
import qa.mobile.pages.MainScreen;
import qa.mobile.pages.SearchScreen;
import qa.mobile.pages.ArticleScreen;

public final class WikipediaTest extends BaseUiTest {
    private MainScreen main;
    @BeforeMethod public void setUp() throws Exception {
        driver = DriverFactory.android();
        main = new MainScreen((AndroidDriver) driver).ready();
    }
    @Test(description = "Главный экран Wikipedia показывает доступную строку поиска")
    public void mainScreenDisplaysSearch() {
        Assert.assertEquals(((AndroidDriver) driver).getCurrentPackage(), "org.wikipedia");
        Assert.assertTrue(main.searchIsVisible(), "Search must be visible after onboarding");
    }
    @DataProvider public Object[][] queries() { return new Object[][]{{"Appium", "Appium"}, {"Selenium", "Selenium"}}; }
    @Test(dataProvider = "queries", description = "Поиск возвращает статью с ожидаемым названием")
    public void searchReturnsMatchingArticle(String query, String expected) {
        SearchScreen search = main.search(query);
        Assert.assertEquals(search.resultTitle(expected), expected);
        Assert.assertEquals(search.query(), query);
    }
    @Test(description = "Открытие результата показывает заголовок и содержимое статьи")
    public void selectedArticleHasCorrectHeading() {
        ArticleScreen article = main.search("Appium").openResult("Appium");
        Assert.assertEquals(article.heading(), "Appium");
        Assert.assertTrue(article.contentIsVisible(), "Article WebView must be visible");
    }
}
