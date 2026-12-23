package com.emsi.telemedecine;

import com.emsi.telemedecine.ui.LoginFrame;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

import javax.swing.SwingUtilities;

@SpringBootApplication
public class TelemedecineApplication  {

    public static void main(String[] args) {
        // headless(false) is REQUIRED, otherwise Swing throws HeadlessException
        ConfigurableApplicationContext ctx = new SpringApplicationBuilder(TelemedecineApplication.class)
                .headless(false)
                .run(args);

        // All Swing work must happen on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> ctx.getBean(LoginFrame.class).ouvrir());

    }
}
