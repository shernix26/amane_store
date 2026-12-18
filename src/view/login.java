/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package view;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JTextField;
import javax.swing.JPasswordField;   // tambahkan di bagian import
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import javax.swing.JToggleButton;

/**
 *
 * @author Lorem Ipsum25
 */
public class login extends javax.swing.JFrame {

    /**
     * Creates new form login
     */
    private final Color warnaPlaceholder = new Color(130, 150, 180);

    public login() {
        initComponents();
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        // USERNAME
        field_username.setOpaque(false);
        field_username.setBackground(new Color(0, 0, 0, 0));
        field_username.setBorder(
                javax.swing.BorderFactory.createEmptyBorder(5, 10, 5, 10)
        );
        field_username.setText("Username");
        field_username.setForeground(warnaPlaceholder);
        field_username.setCaretColor(Color.WHITE);
        field_username.setFont(new Font("Segoe UI", Font.PLAIN, 16));

        field_username.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent evt) {
                if (field_username.getText().equals("Username")) {
                    field_username.setText("");
                    field_username.setForeground(Color.WHITE);
                }
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent evt) {
                if (field_username.getText().isEmpty()) {
                    field_username.setText("Username");
                    field_username.setForeground(warnaPlaceholder);
                }
            }
        });

        // PASSWORD
        field_password.setOpaque(false);
        field_password.setBackground(new Color(0, 0, 0, 0));
        field_password.setBorder(
                javax.swing.BorderFactory.createEmptyBorder(5, 10, 5, 10)
        );
        field_password.setEchoChar((char) 0);
        field_password.setText("Password");
        field_password.setForeground(warnaPlaceholder);
        field_password.setCaretColor(Color.WHITE);
        field_password.setFont(new Font("Segoe UI", Font.PLAIN, 16));

        field_password.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent evt) {
                if (String.valueOf(field_password.getPassword()).equals("Password")) {
                    field_password.setText("");
                    field_password.setEchoChar('•');
                    field_password.setForeground(Color.WHITE);
                }
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent evt) {
                if (field_password.getPassword().length == 0) {
                    field_password.setEchoChar((char) 0);
                    field_password.setText("Password");
                    field_password.setForeground(warnaPlaceholder);
                    jToggleButton1.setSelected(false);
                }
            }
        });

        // SHOW / HIDE PASSWORD
        setupPasswordToggle(jToggleButton1, field_password, "Password");
        
        
        
        component.ResponsifikasiHelper.terapkan(this, jLabel1, "/image_customer_login/login.png");
    }

    private void setupPasswordToggle(
            JToggleButton toggle,
            JPasswordField passwordField,
            String placeholder
    ) {
        toggle.setText("◉");
        toggle.setToolTipText("Show / Hide Password");
        toggle.setForeground(Color.WHITE);
        toggle.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 18));
        toggle.setFocusPainted(false);
        toggle.setBorderPainted(false);
        toggle.setContentAreaFilled(false);
        toggle.setCursor(new Cursor(Cursor.HAND_CURSOR));
        toggle.setSelected(false);

        toggle.addActionListener(e -> {
            String password = String.valueOf(passwordField.getPassword());

            if (password.equals(placeholder)) {
                toggle.setSelected(false);
                passwordField.setEchoChar((char) 0);
                return;
            }

            if (toggle.isSelected()) {
                passwordField.setEchoChar((char) 0);
            } else {
                passwordField.setEchoChar('•');
            }
        });
    }

    public JTextField getField_username() {
        return field_username;
    }

    public JPasswordField getField_password() {
        return field_password;
    }

    public JButton get_login_btn() {
        return login_klik;
    }

    public JButton getRegisterButton() {
        return jButtonRegisterCustomer;
    }

    public JButton getForgotPasswordButton() {
        return jButtonForgotPWCustomer;
    }

    public JButton getBackToFrontPageButton() {
        return jButtonBackToFrontPage;
    }

    public void resetLoginForm() {

        field_username.setText("Username");
        field_username.setForeground(warnaPlaceholder);

        field_password.setEchoChar((char) 0);
        field_password.setText("Password");
        field_password.setForeground(warnaPlaceholder);

        jToggleButton1.setSelected(false);
    }

    public void setUsernameForLogin(String username) {

        field_username.setText(
                username == null ? "" : username
        );

        field_username.setForeground(Color.WHITE);

        field_password.setEchoChar((char) 0);
        field_password.setText("Password");
        field_password.setForeground(warnaPlaceholder);

        jToggleButton1.setSelected(false);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        field_username = new javax.swing.JTextField();
        field_password = new javax.swing.JPasswordField();
        login_klik = new javax.swing.JButton();
        jButtonForgotPWCustomer = new javax.swing.JButton();
        jButtonRegisterCustomer = new javax.swing.JButton();
        jButtonBackToFrontPage = new javax.swing.JButton();
        jToggleButton1 = new javax.swing.JToggleButton();
        jLabel1 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        getContentPane().setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        field_username.setBorder(null);
        field_username.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                field_usernameActionPerformed(evt);
            }
        });
        getContentPane().add(field_username, new org.netbeans.lib.awtextra.AbsoluteConstraints(1340, 460, 330, 70));

        field_password.setBorder(null);
        field_password.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                field_passwordActionPerformed(evt);
            }
        });
        getContentPane().add(field_password, new org.netbeans.lib.awtextra.AbsoluteConstraints(1340, 560, 290, 70));

        login_klik.setBorder(null);
        login_klik.setContentAreaFilled(false);
        login_klik.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                login_klikActionPerformed(evt);
            }
        });
        getContentPane().add(login_klik, new org.netbeans.lib.awtextra.AbsoluteConstraints(1270, 710, 400, 60));

        jButtonForgotPWCustomer.setBorder(null);
        jButtonForgotPWCustomer.setBorderPainted(false);
        jButtonForgotPWCustomer.setContentAreaFilled(false);
        jButtonForgotPWCustomer.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButtonForgotPWCustomerActionPerformed(evt);
            }
        });
        getContentPane().add(jButtonForgotPWCustomer, new org.netbeans.lib.awtextra.AbsoluteConstraints(1480, 650, 200, 40));

        jButtonRegisterCustomer.setBorder(null);
        jButtonRegisterCustomer.setBorderPainted(false);
        jButtonRegisterCustomer.setContentAreaFilled(false);
        getContentPane().add(jButtonRegisterCustomer, new org.netbeans.lib.awtextra.AbsoluteConstraints(1310, 390, 310, 70));

        jButtonBackToFrontPage.setBorder(null);
        jButtonBackToFrontPage.setBorderPainted(false);
        jButtonBackToFrontPage.setContentAreaFilled(false);
        getContentPane().add(jButtonBackToFrontPage, new org.netbeans.lib.awtextra.AbsoluteConstraints(1240, 120, 50, 50));

        jToggleButton1.setBorder(null);
        jToggleButton1.setBorderPainted(false);
        jToggleButton1.setContentAreaFilled(false);
        getContentPane().add(jToggleButton1, new org.netbeans.lib.awtextra.AbsoluteConstraints(1630, 580, 40, 40));

        jLabel1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/image_customer_login/login.png"))); // NOI18N
        getContentPane().add(jLabel1, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 1930, 1010));

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void field_passwordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_field_passwordActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_field_passwordActionPerformed

    private void login_klikActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_login_klikActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_login_klikActionPerformed

    private void field_usernameActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_field_usernameActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_field_usernameActionPerformed

    private void jButtonForgotPWCustomerActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButtonForgotPWCustomerActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jButtonForgotPWCustomerActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info
                    : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException ex) {
            java.util.logging.Logger.getLogger(login.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(login.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(login.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(login.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);
        }

        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new login().setVisible(true);
            }
        });
    }


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPasswordField field_password;
    private javax.swing.JTextField field_username;
    private javax.swing.JButton jButtonBackToFrontPage;
    private javax.swing.JButton jButtonForgotPWCustomer;
    private javax.swing.JButton jButtonRegisterCustomer;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JToggleButton jToggleButton1;
    private javax.swing.JButton login_klik;
    // End of variables declaration//GEN-END:variables
}
