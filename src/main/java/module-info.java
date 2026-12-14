module com.example.stochasticagent {
    requires javafx.controls;
    requires javafx.fxml;


    opens com.example.stochasticagent to javafx.fxml;
    exports com.example.stochasticagent;
}