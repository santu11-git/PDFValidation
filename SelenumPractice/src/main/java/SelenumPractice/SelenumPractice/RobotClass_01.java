package SelenumPractice.SelenumPractice;

import java.awt.Robot;
import java.util.concurrent.ConcurrentHashMap.KeySetView;

import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;

import io.github.bonigarcia.wdm.WebDriverManager;

public class RobotClass_01 {

	public static void main(String[] args) throws InterruptedException {
		// TODO Auto-generated method stub
		
		String SearchBoxXpath="(//input[@name='search'])[1]";
		// Robot Class Part-01
		WebDriverManager.chromedriver().setup();
		WebDriver driver = new ChromeDriver();
		
		driver.get("https://tutorialsninja.com/demo/");
		driver.manage().window().maximize();
		driver.findElement(By.xpath(SearchBoxXpath)).sendKeys("HP");
		Thread.sleep(2000);
		WebElement searchBox= driver.findElement(By.xpath(SearchBoxXpath));
		searchBox.sendKeys(Keys.ENTER);
		Thread.sleep(2000);
		System.out.println("Test Case RunSuccessfully");
		driver.close();
		
	}
	
	// Now do the same operation using robot class:
	
	public static void Robot_Key_enter () throws Exception {
		

		
	}

}
