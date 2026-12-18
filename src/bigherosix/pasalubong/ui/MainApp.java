package bigherosix.pasalubong.ui;

/** Starts the program at the login screen. */
public class MainApp {

    public static void main(String[] args) {
        UiHelper.applyTheme();
        new LoginScreen().setVisible(true);
    }
}
