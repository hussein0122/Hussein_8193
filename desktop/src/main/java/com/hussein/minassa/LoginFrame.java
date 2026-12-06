package com.hussein.minassa;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
public final class LoginFrame extends JFrame {
 private ApiClient api=new ApiClient();
 private final JTextField apiUrl=new JTextField(System.getProperty("minassa.api",System.getenv().getOrDefault("MINASSA_API_URL","http://localhost:8080")));
 private final JTextField email=new JTextField(),fullName=new JTextField(),registerEmail=new JTextField();
 private final JPasswordField password=new JPasswordField(),registerPassword=new JPasswordField();
 private final CardLayout cards=new CardLayout();private final JPanel formCards=new JPanel(cards);
 public LoginFrame(){super("مِنصّة | تسجيل الدخول");setDefaultCloseOperation(EXIT_ON_CLOSE);setSize(1000,680);setMinimumSize(new Dimension(820,580));setLocationRelativeTo(null);getContentPane().setBackground(new Color(245,247,251));
  JPanel root=new JPanel(new GridBagLayout());root.setOpaque(false);root.setBorder(new EmptyBorder(30,30,30,30));
  JPanel card=new JPanel(new BorderLayout(26,20));card.setBackground(Color.WHITE);card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(229,234,242)),new EmptyBorder(34,42,34,42)));card.setPreferredSize(new Dimension(480,540));
  JLabel brand=new JLabel("مِنصّة",SwingConstants.CENTER);brand.setFont(new Font("Dialog",Font.BOLD,36));brand.setForeground(new Color(29,78,216));JLabel tagline=new JLabel("منصتك للتعلّم والاختبارات",SwingConstants.CENTER);tagline.setForeground(new Color(100,116,139));
  JPanel head=new JPanel(new GridLayout(2,1,4,4));head.setOpaque(false);head.add(brand);head.add(tagline);formCards.setOpaque(false);formCards.add(loginForm(),"login");formCards.add(registerForm(),"register");card.add(head,BorderLayout.NORTH);card.add(formCards,BorderLayout.CENTER);root.add(card);add(root);
 }
 private JPanel form(){JPanel p=new JPanel();p.setOpaque(false);p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.setBorder(new EmptyBorder(14,0,0,0));return p;}
 private void label(JPanel p,String s){JLabel l=new JLabel(s);l.setFont(new Font("Dialog",Font.BOLD,14));l.setBorder(new EmptyBorder(8,0,6,0));p.add(l);}
 private void field(JPanel p,JComponent c){c.setMaximumSize(new Dimension(Integer.MAX_VALUE,42));p.add(c);}
 private JButton primary(String s){JButton b=new JButton(s);b.setBackground(new Color(29,78,216));b.setForeground(Color.WHITE);b.setFont(new Font("Dialog",Font.BOLD,15));b.setMaximumSize(new Dimension(Integer.MAX_VALUE,46));return b;}
 private JButton link(String s){JButton b=new JButton(s);b.setBorderPainted(false);b.setContentAreaFilled(false);b.setForeground(new Color(29,78,216));b.setAlignmentX(Component.CENTER_ALIGNMENT);return b;}
 private void configureApi(){api=new ApiClient(apiUrl.getText().trim());}
 private JPanel loginForm(){JPanel p=form();label(p,"رابط الخادم المركزي");field(p,apiUrl);label(p,"البريد الإلكتروني");field(p,email);label(p,"كلمة المرور");field(p,password);p.add(Box.createVerticalStrut(12));JButton go=primary("تسجيل الدخول");go.addActionListener(e->run(()->{configureApi();open(api.login(email.getText().trim(),new String(password.getPassword())));}));p.add(go);JButton sw=link("إنشاء حساب طالب جديد");sw.addActionListener(e->{configureApi();cards.show(formCards,"register");setTitle("مِنصّة | حساب جديد");});p.add(sw);return p;}
 private JPanel registerForm(){JPanel p=form();label(p,"الاسم بالكامل");field(p,fullName);label(p,"البريد الإلكتروني");field(p,registerEmail);label(p,"كلمة المرور (8 أحرف على الأقل)");field(p,registerPassword);p.add(Box.createVerticalStrut(12));JButton go=primary("إنشاء حساب طالب");go.addActionListener(e->run(()->{configureApi();if(fullName.getText().trim().length()<2||!registerEmail.getText().contains("@")||registerPassword.getPassword().length<8)throw new IllegalArgumentException("راجع الاسم والبريد وكلمة المرور.");open(api.register(fullName.getText().trim(),registerEmail.getText().trim(),new String(registerPassword.getPassword())));}));p.add(go);JButton back=link("العودة لتسجيل الدخول");back.addActionListener(e->{cards.show(formCards,"login");setTitle("مِنصّة | تسجيل الدخول");});p.add(back);return p;}
 private void run(Work work){setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));try{work.run();}catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"تعذر إتمام العملية",JOptionPane.ERROR_MESSAGE);}finally{setCursor(Cursor.getDefaultCursor());}}
 private void open(ApiClient.AuthResult r){api.setToken(r.token());dispose();new DashboardFrame(api,r.user()).setVisible(true);}
 @FunctionalInterface private interface Work{void run()throws Exception;}
}