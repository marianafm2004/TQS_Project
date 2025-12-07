/*package com.scoutscouts.functional;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.cucumber.java.en.Then;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ItemManagementBDDTest {
    
    private WebDriver driver;
    private WebDriverWait wait;
    
    @Before
    public void setUp() {
        // Configurar WebDriver (Chrome)
        System.setProperty("webdriver.chrome.driver", "path/to/chromedriver");
        driver = new ChromeDriver();
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        driver.manage().window().maximize();
    }
    
    @After
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }
    
    // KAN-16: Add equipment listing
    @Given("I am logged in as an equipment owner")
    public void i_am_logged_in_as_an_equipment_owner() {
        driver.get("http://localhost:8080/login");
        
        WebElement emailInput = wait.until(ExpectedConditions
            .presenceOfElementLocated(By.id("email")));
        WebElement passwordInput = driver.findElement(By.id("password"));
        WebElement loginButton = driver.findElement(By.cssSelector("button[type='submit']"));
        
        emailInput.sendKeys("owner@test.com");
        passwordInput.sendKeys("password123");
        loginButton.click();
        
        // Wait for dashboard to load
        wait.until(ExpectedConditions.urlContains("/dashboard"));
    }
    
    @Given("I navigate to the add equipment page")
    public void i_navigate_to_the_add_equipment_page() {
        WebElement addEquipmentLink = wait.until(ExpectedConditions
            .elementToBeClickable(By.linkText("Add Equipment")));
        addEquipmentLink.click();
        
        wait.until(ExpectedConditions.urlContains("/items/new"));
    }
    
    @When("I fill in the equipment form with valid data")
    public void i_fill_in_the_equipment_form_with_valid_data() {
        // Fill form
        driver.findElement(By.id("name")).sendKeys("Test Tent - Functional Test");
        driver.findElement(By.id("description")).sendKeys("Tenda para testes funcionais");
        driver.findElement(By.id("price")).sendKeys("25.00");
        driver.findElement(By.id("location")).sendKeys("Lisbon");
        
        // Select category
        WebElement categorySelect = driver.findElement(By.id("category"));
        categorySelect.click();
        driver.findElement(By.xpath("//option[text()='Tents & Shelter']")).click();
        
        // Upload images (simplified)
        driver.findElement(By.id("images")).sendKeys("/path/to/test-image.jpg");
    }
    
    @When("I submit the equipment form")
    public void i_submit_the_equipment_form() {
        WebElement submitButton = driver.findElement(By.cssSelector("button[type='submit']"));
        submitButton.click();
    }
    
    @Then("the equipment should be listed in my inventory")
    public void the_equipment_should_be_listed_in_my_inventory() {
        wait.until(ExpectedConditions.urlContains("/my-items"));
        
        List<WebElement> items = driver.findElements(By.cssSelector(".item-card"));
        boolean found = items.stream()
            .anyMatch(item -> item.getText().contains("Test Tent - Functional Test"));
        
        assertTrue(found, "Equipment should be in inventory");
    }
    
    @Then("the equipment should be visible in the marketplace")
    public void the_equipment_should_be_visible_in_the_marketplace() {
        driver.get("http://localhost:8080/marketplace");
        
        wait.until(ExpectedConditions.presenceOfElementLocated(
            By.cssSelector(".marketplace-item")));
        
        List<WebElement> marketplaceItems = driver.findElements(
            By.cssSelector(".marketplace-item"));
        
        boolean found = marketplaceItems.stream()
            .anyMatch(item -> item.getText().contains("Test Tent - Functional Test"));
        
        assertTrue(found, "Equipment should be visible in marketplace");
    }
    
    // KAN-15: Edit or remove equipment listing
    @Given("I have an equipment item in my inventory")
    public void i_have_an_equipment_item_in_my_inventory() {
        driver.get("http://localhost:8080/my-items");
        
        wait.until(ExpectedConditions.presenceOfElementLocated(
            By.cssSelector(".item-card")));
        
        List<WebElement> items = driver.findElements(By.cssSelector(".item-card"));
        assertFalse(items.isEmpty(), "Should have at least one item in inventory");
    }
    
    @When("I edit the equipment details")
    public void i_edit_the_equipment_details() {
        // Click edit button on first item
        WebElement editButton = driver.findElement(
            By.cssSelector(".item-card .edit-btn"));
        editButton.click();
        
        wait.until(ExpectedConditions.urlContains("/edit"));
        
        // Update fields
        WebElement nameField = driver.findElement(By.id("name"));
        nameField.clear();
        nameField.sendKeys("Updated Tent Name");
        
        WebElement priceField = driver.findElement(By.id("price"));
        priceField.clear();
        priceField.sendKeys("30.00");
        
        // Save changes
        driver.findElement(By.cssSelector("button[type='submit']")).click();
    }
    
    @Then("the equipment details should be updated")
    public void the_equipment_details_should_be_updated() {
        wait.until(ExpectedConditions.urlContains("/my-items"));
        
        // Verify updated details
        WebElement updatedItem = driver.findElement(
            By.xpath("//div[contains(@class, 'item-card') and contains(., 'Updated Tent Name')]"));
        
        assertNotNull(updatedItem);
        assertTrue(updatedItem.getText().contains("30.00"));
    }
    
    @When("I remove the equipment from my inventory")
    public void i_remove_the_equipment_from_my_inventory() {
        // Click delete button
        WebElement deleteButton = driver.findElement(
            By.cssSelector(".item-card .delete-btn"));
        deleteButton.click();
        
        // Confirm deletion
        wait.until(ExpectedConditions.alertIsPresent());
        driver.switchTo().alert().accept();
    }
    
    @Then("the equipment should no longer be in my inventory")
    public void the_equipment_should_no_longer_be_in_my_inventory() {
        wait.until(ExpectedConditions.invisibilityOfElementLocated(
            By.xpath("//div[contains(@class, 'item-card') and contains(., 'Updated Tent Name')]")));
        
        List<WebElement> items = driver.findElements(By.cssSelector(".item-card"));
        boolean found = items.stream()
            .anyMatch(item -> item.getText().contains("Updated Tent Name"));
        
        assertFalse(found, "Equipment should be removed from inventory");
    }
    
    @Then("the equipment should not be visible in the marketplace")
    public void the_equipment_should_not_be_visible_in_the_marketplace() {
        driver.get("http://localhost:8080/marketplace");
        
        wait.until(ExpectedConditions.presenceOfElementLocated(
            By.cssSelector(".marketplace-item")));
        
        List<WebElement> marketplaceItems = driver.findElements(
            By.cssSelector(".marketplace-item"));
        
        boolean found = marketplaceItems.stream()
            .anyMatch(item -> item.getText().contains("Updated Tent Name"));
        
        assertFalse(found, "Equipment should not be in marketplace");
    }
    
    // KAN-17: Set equipment availability and price
    @When("I update the equipment price")
    public void i_update_the_equipment_price() {
        // Navigate to equipment management
        driver.get("http://localhost:8080/my-items");
        
        // Click manage button
        WebElement manageButton = driver.findElement(
            By.cssSelector(".item-card .manage-btn"));
        manageButton.click();
        
        wait.until(ExpectedConditions.urlContains("/manage"));
        
        // Update price
        WebElement priceField = driver.findElement(By.id("dailyPrice"));
        priceField.clear();
        priceField.sendKeys("35.00");
        
        driver.findElement(By.id("savePriceBtn")).click();
        
        // Wait for confirmation
        wait.until(ExpectedConditions.textToBePresentInElement(
            By.id("priceUpdateMessage"), "Price updated successfully"));
    }
    
    @Then("the new price should be reflected")
    public void the_new_price_should_be_reflected() {
        driver.get("http://localhost:8080/marketplace");
        
        WebElement itemPrice = wait.until(ExpectedConditions
            .presenceOfElementLocated(By.xpath(
                "//div[contains(@class, 'marketplace-item') and contains(., 'Updated Tent Name')]//span[@class='price']")));
        
        assertEquals("€35.00/day", itemPrice.getText());
    }
    
    @When("I set availability dates for the equipment")
    public void i_set_availability_dates_for_the_equipment() {
        driver.get("http://localhost:8080/my-items");
        
        WebElement manageButton = driver.findElement(
            By.cssSelector(".item-card .manage-btn"));
        manageButton.click();
        
        wait.until(ExpectedConditions.urlContains("/manage"));
        
        // Go to availability tab
        driver.findElement(By.id("availabilityTab")).click();
        
        // Set availability period
        WebElement startDate = driver.findElement(By.id("startDate"));
        WebElement endDate = driver.findElement(By.id("endDate"));
        
        startDate.sendKeys("2024-12-01");
        endDate.sendKeys("2024-12-15");
        
        driver.findElement(By.id("addAvailabilityBtn")).click();
        
        // Wait for confirmation
        wait.until(ExpectedConditions.textToBePresentInElement(
            By.id("availabilityMessage"), "Availability period added"));
    }
    
    @Then("the equipment should be available for the specified dates")
    public void the_equipment_should_be_available_for_the_specified_dates() {
        driver.get("http://localhost:8080/marketplace");
        
        // Search for item
        WebElement searchBox = driver.findElement(By.id("searchBox"));
        searchBox.sendKeys("Updated Tent Name\n");
        
        // Select dates in calendar
        WebElement calendarStart = driver.findElement(By.id("rentalStartDate"));
        WebElement calendarEnd = driver.findElement(By.id("rentalEndDate"));
        
        calendarStart.sendKeys("2024-12-05");
        calendarEnd.sendKeys("2024-12-10");
        
        driver.findElement(By.id("checkAvailabilityBtn")).click();
        
        // Verify availability
        wait.until(ExpectedConditions.textToBePresentInElement(
            By.id("availabilityStatus"), "Available"));
    }
    
    @When("I block dates for the equipment")
    public void i_block_dates_for_the_equipment() {
        driver.get("http://localhost:8080/my-items");
        
        WebElement manageButton = driver.findElement(
            By.cssSelector(".item-card .manage-btn"));
        manageButton.click();
        
        wait.until(ExpectedConditions.urlContains("/manage"));
        
        // Go to availability tab
        driver.findElement(By.id("availabilityTab")).click();
        
        // Block dates
        WebElement blockStartDate = driver.findElement(By.id("blockStartDate"));
        WebElement blockEndDate = driver.findElement(By.id("blockEndDate"));
        
        blockStartDate.sendKeys("2024-12-20");
        blockEndDate.sendKeys("2024-12-25");
        
        driver.findElement(By.id("blockDatesBtn")).click();
        
        // Wait for confirmation
        wait.until(ExpectedConditions.textToBePresentInElement(
            By.id("blockMessage"), "Dates blocked successfully"));
    }
    
    @Then("the equipment should not be available for the blocked dates")
    public void the_equipment_should_not_be_available_for_the_blocked_dates() {
        driver.get("http://localhost:8080/marketplace");
        
        // Search for item
        WebElement searchBox = driver.findElement(By.id("searchBox"));
        searchBox.sendKeys("Updated Tent Name\n");
        
        // Try to book during blocked period
        WebElement calendarStart = driver.findElement(By.id("rentalStartDate"));
        WebElement calendarEnd = driver.findElement(By.id("rentalEndDate"));
        
        calendarStart.sendKeys("2024-12-22");
        calendarEnd.sendKeys("2024-12-24");
        
        driver.findElement(By.id("checkAvailabilityBtn")).click();
        
        // Verify not available
        wait.until(ExpectedConditions.textToBePresentInElement(
            By.id("availabilityStatus"), "Not available for selected dates"));
    }
}*/