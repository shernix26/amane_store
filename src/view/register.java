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
public class register extends javax.swing.JFrame {

    /**
     * Creates new form login
     */
    private final Color warnaPlaceholder = new Color(130, 150, 180);

    public register() {
        initComponents();
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        // =================================
        // USERNAME
        // =================================
        field_username.setOpaque(false);
        field_username.setBackground(new Color(0, 0, 0, 0));
        field_username.setBorder(
                javax.swing.BorderFactory.createEmptyBorder(5, 10, 5, 10)
        );
        field_username.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        field_username.setCaretColor(Color.WHITE);

        field_username.setText("Username");
        field_username.setForeground(warnaPlaceholder);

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

        // =================================
        // EMAIL
        // =================================
        field_email.setOpaque(false);
        field_email.setBackground(new Color(0, 0, 0, 0));
        field_email.setBorder(
                javax.swing.BorderFactory.createEmptyBorder(5, 10, 5, 10)
        );
        field_email.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        field_email.setCaretColor(Color.WHITE);

        field_email.setText("Email");
        field_email.setForeground(warnaPlaceholder);

        field_email.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent evt) {
                if (field_email.getText().equals("Email")) {
                    field_email.setText("");
                    field_email.setForeground(Color.WHITE);
                }
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent evt) {
                if (field_email.getText().isEmpty()) {
                    field_email.setText("Email");
                    field_email.setForeground(warnaPlaceholder);
                }
            }
        });

        // =================================
        // PASSWORD
        // =================================
        field_password.setOpaque(false);
        field_password.setBackground(new Color(0, 0, 0, 0));
        field_password.setBorder(
                javax.swing.BorderFactory.createEmptyBorder(5, 10, 5, 10)
        );
        field_password.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        field_password.setCaretColor(Color.WHITE);

        field_password.setEchoChar((char) 0);
        field_password.setText("Password");
        field_password.setForeground(warnaPlaceholder);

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
                    jToggleButton2.setSelected(false);
                }
            }
        });

        // =================================
        // CONFIRM PASSWORD
        // =================================
        field_confirm_password.setOpaque(false);
        field_confirm_password.setBackground(new Color(0, 0, 0, 0));
        field_confirm_password.setBorder(
                javax.swing.BorderFactory.createEmptyBorder(5, 10, 5, 10)
        );
        field_confirm_password.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        field_confirm_password.setCaretColor(Color.WHITE);

        field_confirm_password.setEchoChar((char) 0);
        field_confirm_password.setText("Confirm Password");
        field_confirm_password.setForeground(warnaPlaceholder);

        field_confirm_password.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent evt) {
                if (String.valueOf(field_confirm_password.getPassword())
                        .equals("Confirm Password")) {
                    field_confirm_password.setText("");
                    field_confirm_password.setEchoChar('•');
                    field_confirm_password.setForeground(Color.WHITE);
                }
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent evt) {
                if (field_confirm_password.getPassword().length == 0) {
                    field_confirm_password.setEchoChar((char) 0);
                    field_confirm_password.setText("Confirm Password");
                    field_confirm_password.setForeground(warnaPlaceholder);
                    jToggleButton1.setSelected(false);
                }
            }
        });

        // =================================
        // SHOW / HIDE PASSWORD
        // =================================
        setupPasswordToggle(jToggleButton2, field_password);

        setupPasswordToggle(jToggleButton1, field_confirm_password);
        
        
        
        component.ResponsifikasiHelper.terapkan(this, jLabel1, "/image_customer_register/register.png");
    }

    // =================================
    // METHOD SHOW / HIDE PASSWORD
    // =================================
    private void setupPasswordToggle(
            JToggleButton toggle,
            JPasswordField passwordField) {

        toggle.setText("◉");
        toggle.setForeground(Color.WHITE);
        toggle.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 18));
        toggle.setFocusPainted(false);
        toggle.setBorderPainted(false);
        toggle.setContentAreaFilled(false);
        toggle.setCursor(new Cursor(Cursor.HAND_CURSOR));

        toggle.addActionListener(e -> {

            String value = String.valueOf(passwordField.getPassword());

            // Cegah placeholder ikut ditampilkan
            if (value.equals("Password")
                    || value.equals("Confirm Password")) {
                toggle.setSelected(false);
                return;
            }

            if (toggle.isSelected()) {
                // Tampilkan password
                passwordField.setEchoChar((char) 0);
            } else {
                // Sembunyikan password
                passwordField.setEchoChar('•');
            }
        });
    }

    // =================================
    // GETTERS
    // =================================
    public JTextField getField_username() {
        return field_username;
    }

    public JPasswordField getField_password() {
        return field_password;
    }

    public JButton get_login_btn() {
        return jButtonRegisterClick;
    }

    public JButton getBackToFrontPageButton() {
        return jButtonBackToFrontPage;
    }

    public JTextField getField_email() {
        return field_email;
    }

    public JPasswordField getField_confirm_password() {
        return field_confirm_password;
    }

    public JButton getRegisterButton() {
        return jButtonRegisterClick;
    }

    public JButton getBackToLoginButton() {
        return jButtonBackToFrontPage;
    }

    public void resetRegisterForm() {

        field_username.setText("Username");
        field_username.setForeground(warnaPlaceholder);

        field_email.setText("Email");
        field_email.setForeground(warnaPlaceholder);

        field_password.setEchoChar((char) 0);
        field_password.setText("Password");
        field_password.setForeground(warnaPlaceholder);

        jToggleButton2.setSelected(false);

        field_confirm_password.setEchoChar((char) 0);
        field_confirm_password.setText("Confirm Password");
        field_confirm_password.setForeground(warnaPlaceholder);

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
        jButtonRegisterClick = new javax.swing.JButton();
        jButtonBackToFrontPage = new javax.swing.JButton();
        field_email = new javax.swing.JTextField();
        field_confirm_password = new javax.swing.JPasswordField();
        jToggleButton1 = new javax.swing.JToggleButton();
        jToggleButton2 = new javax.swing.JToggleButton();
        jLabel1 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        getContentPane().setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        field_username.setBorder(null);
        field_username.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                field_usernameActionPerformed(evt);
            }
        });
        getContentPane().add(field_username, new org.netbeans.lib.awtextra.AbsoluteConstraints(1330, 390, 330, 60));

        field_password.setBorder(null);
        field_password.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                field_passwordActionPerformed(evt);
            }
        });
        getContentPane().add(field_password, new org.netbeans.lib.awtextra.AbsoluteConstraints(1330, 560, 290, 50));

        jButtonRegisterClick.setBorder(null);
        jButtonRegisterClick.setContentAreaFilled(false);
        jButtonRegisterClick.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButtonRegisterClickActionPerformed(evt);
            }
        });
        getContentPane().add(jButtonRegisterClick, new org.netbeans.lib.awtextra.AbsoluteConstraints(1270, 730, 400, 60));

        jButtonBackToFrontPage.setBorder(null);
        jButtonBackToFrontPage.setBorderPainted(false);
        jButtonBackToFrontPage.setContentAreaFilled(false);
        getContentPane().add(jButtonBackToFrontPage, new org.netbeans.lib.awtextra.AbsoluteConstraints(1240, 120, 50, 50));

        field_email.setBorder(null);
        field_email.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                field_emailActionPerformed(evt);
            }
        });
        getContentPane().add(field_email, new org.netbeans.lib.awtextra.AbsoluteConstraints(1330, 470, 320, 60));

        field_confirm_password.setBorder(null);
        getContentPane().add(field_confirm_password, new org.netbeans.lib.awtextra.AbsoluteConstraints(1330, 640, 290, 50));

        jToggleButton1.setBorder(null);
        jToggleButton1.setBorderPainted(false);
        jToggleButton1.setContentAreaFilled(false);
        getContentPane().add(jToggleButton1, new org.netbeans.lib.awtextra.AbsoluteConstraints(1630, 650, 30, 30));

        jToggleButton2.setBorder(null);
        jToggleButton2.setBorderPainted(false);
        jToggleButton2.setContentAreaFilled(false);
        getContentPane().add(jToggleButton2, new org.netbeans.lib.awtextra.AbsoluteConstraints(1630, 570, 30, 30));

        jLabel1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/image_customer_register/register.png"))); // NOI18N
        getContentPane().add(jLabel1, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 1930, 1010));

        pack();
    }// </editor-fold>//GEN-END:initComponents


    private void field_passwordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_field_passwordActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_field_passwordActionPerformed

    private void jButtonRegisterClickActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButtonRegisterClickActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jButtonRegisterClickActionPerformed

    private void field_usernameActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_field_usernameActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_field_usernameActionPerformed

    private void field_emailActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_field_emailActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_field_emailActionPerformed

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
            java.util.logging.Logger.getLogger(register.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);

        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(register.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);

        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(register.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);

        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(register.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);
        }

        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new register().setVisible(true);
            }
        });
    }


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPasswordField field_confirm_password;
    private javax.swing.JTextField field_email;
    private javax.swing.JPasswordField field_password;
    private javax.swing.JTextField field_username;
    private javax.swing.JButton jButtonBackToFrontPage;
    private javax.swing.JButton jButtonRegisterClick;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JToggleButton jToggleButton1;
    private javax.swing.JToggleButton jToggleButton2;
    // End of variables declaration//GEN-END:variables
}
