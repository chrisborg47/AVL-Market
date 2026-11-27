package com.avlmarket.ui.shell;

import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.common.Ui;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Encabezado institucional común a todas las vistas. */
public final class AppHeader extends StackPane {

    private final Label moduleChip = Ui.label("", "header-chip");

    public AppHeader() {
        getStyleClass().add("app-header");
        setId("app-header");

        // Logotipo oficial; el recorte solo elimina los márgenes transparentes del propio asset.
        ImageView logo = Assets.cropped("originales/logo-horizontal.png", 0.02, 0.15, 0.98, 0.83, 84);
        logo.setId("header-logo");

        Region divider = new Region();
        divider.getStyleClass().add("header-divider");
        moduleChip.setId("header-module");

        VBox institution = new VBox(1,
                Ui.label("Universidad Latina de Costa Rica", "institution-title"),
                Ui.label("Ingeniería en Sistemas · Estructura de Datos", "institution-subtitle"));
        institution.setAlignment(Pos.CENTER_LEFT);
        HBox institutionBlock = new HBox(14, Assets.icon("university", false, 40), institution);
        institutionBlock.setAlignment(Pos.CENTER_LEFT);

        HBox content = new HBox(22, logo, divider, moduleChip, Ui.hSpacer(), institutionBlock);
        content.setAlignment(Pos.CENTER_LEFT);

        ImageView waves = Assets.view("decoracion/header-waves.png", 0, 112);
        waves.setMouseTransparent(true);
        StackPane.setAlignment(waves, Pos.BOTTOM_RIGHT);
        waves.setTranslateX(-300);
        waves.setTranslateY(14);
        waves.setOpacity(0.85);

        getChildren().addAll(waves, content);
    }

    public void setModule(View view) {
        moduleChip.setText(view.title());
    }
}
