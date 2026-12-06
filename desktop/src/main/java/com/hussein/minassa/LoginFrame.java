package com.hussein.minassa;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public final class LoginFrame extends JFrame {
  private final ApiClient api = new ApiClient();
  private final JTextField email = new JTextField();
  private final JPasswordField password = new JPasswordField();
  private final JTextField fullName = new JTextField();
  private final CardLayout cards = new CardLayout();
  private final JPanel formCards = new JPanel(cards);
  private boolean registering;

  public LoginFrame() {
    super("مِنصّة | تسجيل الدخول");
    setDefaultCloseOperation(EXIT_ON_CLOSE);
    setSize(1000, 680); setMinimumSize(new Dimension(820, 580)); setLocationRelativeTo(null);
    getContentPane().setBackground(new Color(245,247,251));
    JPanel root = new JPanel(new GridBagLayout()); root.setOpaque(false); root.setBorder(new EmptyBorder(32,32,32,32));
    JPanel card = new JPanel(new BorderLayout(28,18)); card.setBackground(Color.WHITE);
    card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(229,234,242)), new EmptyBorder(38,44,38,44)));
    card.setPreferredSize(new Dimension(490,540));
    JLabel brand = new JLabel("مِنصّة"); brand.setFont(new Font("Dialog",Font.BOLD,34)); brand.setForeground(new Color(29,78,216)); brand.setHorizontalAlignment(SwingConstants.CENTER);
    JLabel tagline = new JLabel("منصتك للتعلّم والاختبارات", SwingConstants.CENTER); tagline.setForeground(new Color(100,116,139));
    JPanel header = new JPanel(new GridLayout(2,1,4,4)); header.setOpaque(false); header.add(brand); header.add(tagline);
    formCards.setOpaque(false); formCards.add(loginForm(),"login"); formCards.add(registerForm(),"register");
    card.add(header,BorderLayout.NORTH); card.add(formCards,BorderLayout.CENTER);
    root.add(card); add(root);
  }

  private JPanel loginForm() {
    JPanel p = formPanel();
    addLabel(p,"البريد الإلكتروني"); p.add(email); addLabel(p,"كلمة المرور"); p.add(password);
    JButton submit = primary("تسجيل الدخول"); submit.addActionListener(e -> authenticate(false));
    JButton switchMode = link("إنشاء حساب جديد"); switchMode.addActionListener(e -> { registering=true; cards.show(formCards,"register"); setTitle("مِنصّة | حساب جديد"); });
    p.add(Box.createVerticalStrut(8)); p.add(submit); p.add(switchMode); return p;
  }
  private JPanel registerForm() {
    JPanel p = formPanel();
    addLabel(p,"الاسم بالكامل"); p.add(fullName); addLabel(p,"البريد الإلكتروني"); p.add(new JLabel("سيتم استخدام البريد لتسجيل الدخول"));
    JTextField regEmail = new JTextField(); addLabel(p,"البريد الإلكتروني"); p.add(regEmail);
    JPasswordField regPassword = new JPasswordField(); addLabel(p,"كلمة المرور"); p.add(regPassword);
    JButton submit=primary("إنشاء حساب طالب"); submit.addActionListener(e -> {
      try { authenticateRegister(fullName.getText().trim(),regEmail.getText().trim(),new String(regPassword.getPassword())); }
      catch(Exception ex){ error(ex); }
    });
    JButton back=link("العودة لتسجيل الدخول"); back.addActionListener(e -> { registering=false; cards.show(formCards,"login"); setTitle("مِنصّة | تسجيل الدخول"); });
    p.add(submit); p.add(back); return p;
  }
  private JPanel formPanel(){ JPanel p=new JPanel(); p.setOpaque(false); p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS)); p.setBorder(new EmptyBorder(16,0,0,0)); return p; }
  private void addLabel(JPanel p,String s){ JLabel l=new JLabel(s); l.setAlignmentX(Component.RIGHT_ALIGNMENT); l.setFont(new Font("Dialog",Font.BOLD,14)); l.setBorder(new EmptyBorder(8,0,7,0)); p.add(l); }
  private JButton primary(String s){ JButton b=new JButton(s); b.setBackground(new Color(29,78,216)); b.setForeground(Color.WHITE); b.setFont(new Font("Dialog",Font.BOLD,15)); b.setMaximumSize(new Dimension(Integer.MAX_VALUE,46)); return b; }
  private JButton link(String s){ JButton b=new JButton(s); b.setBorderPainted(false); b.setContentAreaFilled(false); b.setForeground(new Color(29,78,216)); b.setAlignmentX(Component.CENTER_ALIGNMENT); return b; }
  private void authenticate(boolean ignored) { try { var result=api.login(email.getText().trim(),new String(password.getPassword())); openDashboard(result); } catch(Exception ex){error(ex);} }
  private void authenticateRegister(String name,String mail,String pass) throws Exception {
    if(name.length()<2 || !mail.contains("@") || pass.length()<8) throw new IllegalArgumentException("أدخل الاسم والبريد الصحيح وكلمة مرور من 8 أحرف على الأقل.");
    openDashboard(api.register(name,mail,pass));
  }
  private void openDashboard(ApiClient.AuthResult result){ api.setToken(result.token()); dispose(); new DashboardFrame(result.user()).setVisible(true); }
  private void error(Exception ex){ JOptionPane.showMessageDialog(this,ex.getMessage(),"تعذر إتمام العملية",JOptionPane.ERROR_MESSAGE); }
}