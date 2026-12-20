package qa.support;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public abstract class BaseUiTest {
    protected WebDriver driver;
    @AfterMethod(alwaysRun = true)
    public void captureAndQuit(ITestResult result) throws Exception {
        try {
            if (driver != null) {
                Path dir = Path.of("target", "evidence");
                Files.createDirectories(dir);
                String name = getClass().getSimpleName() + "-" + result.getMethod().getMethodName()
                    + "-" + System.currentTimeMillis();
                try {
                    Files.write(dir.resolve(name + ".png"), ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
                    if (!result.isSuccess()) Files.writeString(dir.resolve(name + ".xml"), driver.getPageSource(), StandardCharsets.UTF_8);
                } catch (Exception e) { System.err.println("Could not capture evidence: " + e.getMessage()); }
            }
        } finally {
            if (driver != null) { driver.quit(); driver = null; }
        }
    }
}
