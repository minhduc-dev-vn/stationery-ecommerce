package com.bookstore.backend.selenium;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class OrderSeleniumTest {

  private WebDriver driver;
  private WebDriverWait wait;

  private static final String BASE_URL = "http://localhost:5173";
  private static final String BOOK_DETAIL_URL = BASE_URL + "/book/tam-ly-hoc-cho-lua-tuoi-30";

  private static String customerEmail;
  private static final String PASSWORD = "LocalDemo-T01!";

  @BeforeAll
  static void createCustomer() {
    customerEmail = BrowserFixture.newCustomerWithAddress(PASSWORD);
  }

  @BeforeEach
  void setUp() {
    driver = BrowserFixture.browser();
    wait = new WebDriverWait(driver, Duration.ofSeconds(15));
  }

  @AfterEach
  void tearDown() {
    if (driver != null) driver.quit();
  }

  // ================== HELPER ==================

  private void login() {
    driver.get(BASE_URL + "/login");

    wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("email")))
        .sendKeys(customerEmail);
    driver.findElement(By.name("password")).sendKeys(PASSWORD);

    WebElement loginButton =
        wait.until(
            ExpectedConditions.elementToBeClickable(
                By.xpath("//button[contains(text(),'Đăng nhập')]")));
    loginButton.click();

    wait.until(ExpectedConditions.not(ExpectedConditions.urlContains("/login")));
  }

  private void addBookToCart() {
    driver.get(BOOK_DETAIL_URL);
    WebElement addBtn =
        wait.until(
            ExpectedConditions.elementToBeClickable(
                By.cssSelector("[data-testid='btn-add-to-cart']")));
    addBtn.click();

    wait.until(
        ExpectedConditions.textToBePresentInElementLocated(
            By.cssSelector("[data-testid='cart'] small"), "1"));
  }

  // ================== TEST CASE ==================

  @Test
  @Order(1)
  @DisplayName("TC_ORD_003 - Đặt hàng (tạo đơn)")
  void TC_ORD_003_createOrder() {
    login();
    addBookToCart();

    // Vào giỏ hàng
    driver.get(BASE_URL + "/cart");

    // Click nút Thanh toán
    WebElement checkoutBtn =
        wait.until(
            ExpectedConditions.elementToBeClickable(
                By.cssSelector("[data-testid='btn-checkout']")));
    ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", checkoutBtn);
    ((JavascriptExecutor) driver).executeScript("arguments[0].click();", checkoutBtn);

    // Chờ trang checkout
    wait.until(ExpectedConditions.urlContains("/checkout"));

    // Use the saved address of this run's customer.
    wait.until(
        ExpectedConditions.presenceOfElementLocated(
            By.cssSelector("select[name='city'] option[value='Hà Nội']")));
    WebElement addressOption =
        wait.until(
            ExpectedConditions.presenceOfElementLocated(
                By.xpath("//select[not(@name)]/option[contains(., '1 Đường Mẫu')]")));
    new Select(addressOption.findElement(By.xpath("..")))
        .selectByValue(addressOption.getAttribute("value"));
    wait.until(
        d -> "Phường Hoàn Kiếm".equals(d.findElement(By.name("ward")).getDomProperty("value")));

    // Chọn COD
    WebElement codLabel = driver.findElement(By.cssSelector("label[for='paymethod-cod']"));
    ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", codLabel);
    ((JavascriptExecutor) driver).executeScript("arguments[0].click();", codLabel);

    // Click nút Đặt hàng
    WebElement submitBtn = driver.findElement(By.xpath("//button[contains(text(),'Đặt hàng')]"));
    ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", submitBtn);
    ((JavascriptExecutor) driver).executeScript("arguments[0].click();", submitBtn);

    // Chờ redirect trang result
    wait.until(ExpectedConditions.urlContains("/order-result?result=successful"));

    assertTrue(
        driver.getCurrentUrl().contains("/order-result?result=successful"),
        "Đơn hàng phải tạo thành công");
  }
}
