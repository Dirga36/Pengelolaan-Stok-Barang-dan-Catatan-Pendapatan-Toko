module com.aplikasi_pengelolaan_dan_pencatatan {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.xerial.sqlitejdbc;

    opens com.aplikasi_pengelolaan_dan_pencatatan to javafx.fxml;
    exports com.aplikasi_pengelolaan_dan_pencatatan;
    exports com.aplikasi_pengelolaan_dan_pencatatan.model;
    exports com.aplikasi_pengelolaan_dan_pencatatan.service;
    exports com.aplikasi_pengelolaan_dan_pencatatan.util;
}
