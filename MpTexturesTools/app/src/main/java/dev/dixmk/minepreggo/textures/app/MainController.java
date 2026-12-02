package dev.dixmk.minepreggo.textures.app;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import dev.dixmk.minepreggo.textures.logic.FolderProcessor;
import dev.dixmk.minepreggo.textures.logic.SplitReport;
import javafx.application.HostServices;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Window;

public class MainController {
	private static final String APP_NAME = "MP Textures Tools";
	private static final String DEFAULT_OUTPUT_NAME = "output";

	@FXML private TextField inputTextField;
	@FXML private TextField outputTextField;
	@FXML private Button splitButton;
	@FXML private TextArea outputTextArea;

	private Path inputPath;
	private Path outputPath;
	/** Once the user picks an output folder, choosing another input no longer replaces it. */
	private boolean customOutput;
	private boolean running;

	private HostServices hostServices;

	@FXML
	private void initialize() {
		refresh();
	}

	@FXML
	private void onActionBrowseInput(ActionEvent event) {
		Path path = chooseDirectory(event, "Select the textures folder", inputPath);
		if (path == null) {
			return;
		}
		inputPath = path;
		if (!customOutput) {
			outputPath = path.resolve(DEFAULT_OUTPUT_NAME);
		}
		refresh();
	}

	@FXML
	private void onActionBrowseOutput(ActionEvent event) {
		Path path = chooseDirectory(event, "Select the output folder", outputPath);
		if (path != null) {
			outputPath = path;
			customOutput = true;
			refresh();
		}
	}

	@FXML
	private void onActionSplit() {
		Path input = inputPath;
		Path output = outputPath;
		Task<SplitReport> task = new Task<>() {
			@Override
			protected SplitReport call() {
				return FolderProcessor.process(input, output);
			}
		};
		task.setOnSucceeded(e -> finish(task.getValue().format() + "\n\nOutput: " + output));
		task.setOnFailed(e -> finish("[ERROR] unexpected failure: " + task.getException()));

		running = true;
		refresh();
		outputTextArea.setText("Splitting...");

		// Off the UI thread, so the window keeps responding with large folders.
		Thread thread = new Thread(task, "texture-splitter");
		thread.setDaemon(true);
		thread.start();
	}

	private void finish(String message) {
		running = false;
		refresh();
		outputTextArea.setText(message);
	}

	@FXML
	private void onActionAboutMenuItem() {
		Alert alert = new Alert(Alert.AlertType.INFORMATION);
		alert.setTitle("About");
		alert.setHeaderText(APP_NAME);
		alert.setContentText("Split Minecraft player textures of 64x192 or 128x384 "
				+ "into the skin part and the extra part.");
		alert.showAndWait();
	}

	@FXML
	private void onActionAboutAutorItem() {
		Hyperlink github = new Hyperlink("https://github.com/Diax616/MinepreggoTools.git");
		github.setOnAction(e -> hostServices.showDocument(github.getText()));
		Hyperlink deviantart = new Hyperlink("https://www.deviantart.com/dixmk");
		deviantart.setOnAction(e -> hostServices.showDocument(deviantart.getText()));
		VBox content = new VBox(8, new Label("DixMK"), new Label("Java programmer and cheap artist that's rooted in the pregnancy fetish."), github, deviantart);
		Alert alert = new Alert(Alert.AlertType.INFORMATION);
		alert.setTitle("Author");
		alert.setHeaderText(APP_NAME);
		alert.getDialogPane().setContent(content);
		alert.showAndWait();
	}

	/** Show the chosen folders and enable Split only when it can run. */
	private void refresh() {
		inputTextField.setText(inputPath == null ? "" : inputPath.toString());
		outputTextField.setText(outputPath == null ? "" : outputPath.toString());
		splitButton.setDisable(running || inputPath == null || outputPath == null);
	}

	private Path chooseDirectory(ActionEvent event, String title, Path current) {
		DirectoryChooser chooser = new DirectoryChooser();
		chooser.setTitle(title);

		// The default output folder may not exist yet, and the chooser rejects missing folders.
		Path initial = current;
		while (initial != null && !Files.isDirectory(initial)) {
			initial = initial.getParent();
		}
		if (initial != null) {
			chooser.setInitialDirectory(initial.toFile());
		}

		Window window = ((Node) event.getSource()).getScene().getWindow();
		File directory = chooser.showDialog(window);
		return directory == null ? null : directory.toPath();
	}

	public void setHostServices(HostServices hostServices) {
		this.hostServices = hostServices;
	}
}
