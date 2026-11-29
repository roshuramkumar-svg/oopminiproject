package com.lumen.ui;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import java.awt.Desktop;
import java.net.URI;
public class LumenController {
 private final int port;
 @FXML private Label statusLabel;
 public LumenController(int port){this.port=port;}
 @FXML private void initialize(){statusLabel.setText("Sign in to open your private planner in the browser.");}
 @FXML private void openWeb(){try{Desktop.getDesktop().browse(URI.create("http://localhost:"+port+"/login.html"));}catch(Exception e){new Alert(Alert.AlertType.ERROR,"Could not open the sign-in page: "+e.getMessage()).showAndWait();}}
}
