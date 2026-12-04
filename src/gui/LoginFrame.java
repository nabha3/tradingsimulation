package gui;

import exceptions.UserNotFoundException;
import exceptions.WrongPasswordException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import model.Market;
import model.User;
import model.UserRegistry;

/**
 * The login window supports signing in and creating a trader account.
 */
public class LoginFrame extends JFrame {
    private UserRegistry registry;
    private Market market;

    private JTextField idField;
    private JPasswordField passwordField;
    private JLabel messageLabel;

    public LoginFrame(UserRegistry registry, Market market) {
        this.registry = registry;
        this.market = market;
        buildScreen();
    }

    // Builds a calm, centered sign-in card with clear account actions.
    private void buildScreen() {
        setTitle("BullRun | Sign in");
        setIconImage(BullRunLogo.image(128));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        getContentPane().setBackground(UITheme.BACKGROUND);

        JPanel page = new JPanel(new BorderLayout(0, 18));
        page.setBackground(UITheme.BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));

        JPanel brand = new JPanel(new BorderLayout(0, 5));
        brand.setOpaque(false);
        JPanel brandLine = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        brandLine.setOpaque(false);
        brandLine.add(new JLabel(new BullRunLogo(44)));
        JLabel title = new JLabel("BullRun", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 30));
        title.setForeground(UITheme.TEXT);
        brandLine.add(title);
        JLabel subtitle = new JLabel("Your virtual market, one clear view", SwingConstants.CENTER);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitle.setForeground(UITheme.MUTED);
        brand.add(brandLine, BorderLayout.CENTER);
        brand.add(subtitle, BorderLayout.SOUTH);
        page.add(brand, BorderLayout.NORTH);

        JPanel card = UITheme.surface();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel welcome = new JLabel("Sign in to continue");
        welcome.setFont(new Font("SansSerif", Font.BOLD, 18));
        welcome.setForeground(UITheme.TEXT);
        idField = new JTextField();
        passwordField = new JPasswordField();
        card.add(welcome);
        card.add(Box.createVerticalStrut(16));
        card.add(UITheme.fieldGroup("USER ID", idField));
        card.add(Box.createVerticalStrut(12));
        JPanel passwordGroup = new JPanel(new BorderLayout(0, 5));
        passwordGroup.setOpaque(false);
        passwordGroup.add(UITheme.fieldGroup("PASSWORD", passwordField), BorderLayout.CENTER);
        JCheckBox showPassword = new JCheckBox("Show password");
        showPassword.setOpaque(false);
        showPassword.setForeground(UITheme.MUTED);
        char passwordEcho = passwordField.getEchoChar();
        showPassword.addActionListener(e -> passwordField.setEchoChar(
                showPassword.isSelected() ? (char) 0 : passwordEcho));
        passwordGroup.add(showPassword, BorderLayout.SOUTH);
        card.add(passwordGroup);
        card.add(Box.createVerticalStrut(16));
        JButton loginButton = new JButton("Sign in");
        JButton createAccountButton = new JButton("Create an account");
        UITheme.styleButton(loginButton, true);
        UITheme.styleButton(createAccountButton, false);
        loginButton.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        createAccountButton.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        createAccountButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        card.add(loginButton);
        card.add(Box.createVerticalStrut(8));
        card.add(createAccountButton);
        messageLabel = new JLabel(" ", SwingConstants.CENTER);
        messageLabel.setForeground(UITheme.LOSS);
        messageLabel.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        card.add(Box.createVerticalStrut(8));
        card.add(messageLabel);

        card.setPreferredSize(new Dimension(420, 380));
        JPanel cardHolder = new JPanel(new GridBagLayout());
        cardHolder.setOpaque(false);
        cardHolder.add(card);
        page.add(cardHolder, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        ActionListener loginAction = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                attemptLogin();
            }
        };
        loginButton.addActionListener(loginAction);
        passwordField.addActionListener(loginAction);
        idField.addActionListener(loginAction);
        createAccountButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                createAccount();
            }
        });

        setMinimumSize(new Dimension(440, 520));
        setSize(480, 560);
        setLocationRelativeTo(null);
    }
    // Collects new trader details and asks the registry to validate and save them.
    private void createAccount() {
        JTextField newIdField = new JTextField();
        JTextField nameField = new JTextField();
        JPasswordField newPasswordField = new JPasswordField();
        JPasswordField confirmPasswordField = new JPasswordField();

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 10));
        form.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        form.add(UITheme.fieldGroup("USER ID", newIdField));
        form.add(UITheme.fieldGroup("YOUR NAME", nameField));
        form.add(UITheme.fieldGroup("PASSWORD (8+ CHARACTERS)", newPasswordField));
        form.add(UITheme.fieldGroup("CONFIRM PASSWORD", confirmPasswordField));

        int result = javax.swing.JOptionPane.showConfirmDialog(this, form,
                "Create Trader Account", javax.swing.JOptionPane.OK_CANCEL_OPTION,
                javax.swing.JOptionPane.PLAIN_MESSAGE);
        if (result != javax.swing.JOptionPane.OK_OPTION) {
            return;
        }

        String password = new String(newPasswordField.getPassword());
        String confirmation = new String(confirmPasswordField.getPassword());
        if (!password.equals(confirmation)) {
            messageLabel.setForeground(Color.RED);
            messageLabel.setText("The passwords do not match.");
            return;
        }

        try {
            String id = newIdField.getText().trim();
            registry.registerTrader(id, nameField.getText(), password);
            idField.setText(id);
            passwordField.setText("");
            messageLabel.setForeground(new Color(0, 128, 0));
            messageLabel.setText("Account created. Log in with your new details.");
        } catch (IllegalArgumentException e) {
            messageLabel.setForeground(Color.RED);
            messageLabel.setText(e.getMessage());
        } catch (IOException e) {
            messageLabel.setForeground(Color.RED);
            messageLabel.setText("Could not save account: " + e.getMessage());
        }
    }

    // Reads the fields, asks the registry to check them, and reacts to the result.
    private void attemptLogin() {
        String id = idField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (id.isEmpty() || password.isEmpty()) {
            messageLabel.setText("Please enter both ID and password.");
            return;
        }

        try {
            User user = registry.login(id, password);
            new MainFrame(user, market, registry).setVisible(true);
            dispose();                                  // close the login window
        } catch (UserNotFoundException e) {
            messageLabel.setText(e.getMessage());
        } catch (WrongPasswordException e) {
            messageLabel.setText(e.getMessage());
            passwordField.setText("");
        }
    }
}
