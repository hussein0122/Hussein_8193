package com.hussein.minassa;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public final class DashboardFrame extends JFrame {
  private final ApiClient.User user;
  private final JPanel content = new JPanel(new BorderLayout(18,18));
  private final Color blue = new Color(29,78,216);
  public DashboardFrame(ApiClient.User user) {
    super("مِنصّة | لوحة التحكم"); this.user=user;
    setDefaultCloseOperation(EXIT_ON_CLOSE); setSize(1180,760); setMinimumSize(new Dimension(900,620)); setLocationRelativeTo(null);
    JPanel shell=new JPanel(new BorderLayout()); shell.setBackground(new Color(245,247,251)); shell.setBorder(new EmptyBorder(18,18,18,18));
    JPanel sidebar=new JPanel(); sidebar.setPreferredSize(new Dimension(230,0)); sidebar.setBackground(Color.WHITE); sidebar.setLayout(new BoxLayout(sidebar,BoxLayout.Y_AXIS)); sidebar.setBorder(new EmptyBorder(24,16,24,16));
    JLabel logo=new JLabel("مِنصّة"); logo.setForeground(blue); logo.setFont(new Font("Dialog",Font.BOLD,28)); logo.setAlignmentX(Component.RIGHT_ALIGNMENT); sidebar.add(logo);
    JLabel role=new JLabel(user.role().equals("TEACHER")?"حساب معلم":user.role().equals("ADMIN")?"حساب إدارة":"حساب طالب"); role.setForeground(new Color(100,116,139)); role.setBorder(new EmptyBorder(8,0,26,0)); role.setAlignmentX(Component.RIGHT_ALIGNMENT); sidebar.add(role);
    String[] items=user.role().equals("TEACHER")?new String[]{"نظرة عامة","المواد الدراسية","الامتحانات","نتائج الطلاب"}:new String[]{"نظرة عامة","الامتحانات المتاحة","سجل النتائج"};
    for(String item:items){ JButton b=new JButton(item); b.setHorizontalAlignment(SwingConstants.RIGHT); b.setMaximumSize(new Dimension(Integer.MAX_VALUE,44)); b.setBackground(Color.WHITE); b.setBorder(new EmptyBorder(10,12,10,12)); b.addActionListener(e->showPage(item)); sidebar.add(b); sidebar.add(Box.createVerticalStrut(7)); }
    sidebar.add(Box.createVerticalGlue()); JButton logout=new JButton("تسجيل الخروج"); logout.addActionListener(e->{dispose(); new LoginFrame().setVisible(true);}); sidebar.add(logout);
    JPanel main=new JPanel(new BorderLayout(0,18)); main.setOpaque(false);
    JPanel top=new JPanel(new BorderLayout()); top.setOpaque(false);
    JLabel welcome=new JLabel("أهلاً، "+user.fullName()); welcome.setFont(new Font("Dialog",Font.BOLD,23)); top.add(welcome,BorderLayout.EAST);
    JLabel email=new JLabel(user.email()); email.setForeground(new Color(100,116,139)); top.add(email,BorderLayout.WEST);
    content.setOpaque(false); showPage("نظرة عامة"); main.add(top,BorderLayout.NORTH); main.add(content,BorderLayout.CENTER);
    shell.add(sidebar,BorderLayout.EAST); shell.add(main,BorderLayout.CENTER); setContentPane(shell);
  }
  private JPanel card(String title,String detail){ JPanel p=new JPanel(new BorderLayout(8,12)); p.setBackground(Color.WHITE); p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(229,234,242)),new EmptyBorder(22,22,22,22))); JLabel t=new JLabel(title); t.setFont(new Font("Dialog",Font.BOLD,18)); JLabel d=new JLabel(detail); d.setForeground(new Color(100,116,139)); p.add(t,BorderLayout.NORTH); p.add(d,BorderLayout.CENTER); return p; }
  private void showPage(String page){
    content.removeAll(); JLabel heading=new JLabel(page); heading.setFont(new Font("Dialog",Font.BOLD,25)); heading.setBorder(new EmptyBorder(0,0,10,0));
    JPanel body=new JPanel(new GridLayout(0,2,16,16)); body.setOpaque(false);
    body.add(card("حسابك جاهز","تم تسجيل الدخول بنجاح إلى منصة مِنصّة."));
    body.add(card("نوع الحساب",user.role().equals("TEACHER")?"معلم":user.role().equals("ADMIN")?"إدارة":"طالب"));
    body.add(card("الخطوة التالية","سيتم ربط إدارة المواد والامتحانات والنتائج بواجهة الخدمة المركزية في مراحل التحويل التالية."));
    JPanel wrap=new JPanel(new BorderLayout()); wrap.setOpaque(false); wrap.add(heading,BorderLayout.NORTH); wrap.add(body,BorderLayout.CENTER); content.add(wrap); content.revalidate(); content.repaint();
  }
}