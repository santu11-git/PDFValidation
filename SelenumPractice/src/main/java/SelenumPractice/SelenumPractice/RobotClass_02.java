package SelenumPractice.SelenumPractice;

import java.awt.AWTException;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;

import io.github.bonigarcia.wdm.WebDriverManager;

public class RobotClass_02 {

	public static void main(String[] args) throws InterruptedException, AWTException, IOException {
		// TODO Auto-generated method stub
		
		// Capturing Screenshots using Pixel
		String SearchBoxXpath="(//input[@name='search'])[1]";
		// Robot Class Part-01
		WebDriverManager.chromedriver().setup();
		WebDriver driver = new ChromeDriver();
		
		driver.get("https://tutorialsninja.com/demo/");
		driver.manage().window().maximize();
		Thread.sleep(2000);
		Robot robot = new Robot();
		// Use Selenium to get the x, y coordinates and the dimensions (width, height) of the text box.

		Rectangle rectangle = new Rectangle(25, 50, 1900, 1000);
		BufferedImage image=robot.createScreenCapture(rectangle);
		File outputFile = new File("C:\\Users\\SREETOMA\\OneDrive\\Desktop\\seleniumE2EPractice\\SelenumPractice\\src\\main\\resources\\Screenshots\\robot.png");

        ImageIO.write(image, "PNG", outputFile);

        System.out.println("Screenshot saved successfully.");

		driver.close();
	}

}
