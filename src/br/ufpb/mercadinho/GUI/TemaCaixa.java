package br.ufpb.mercadinho.GUI;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableModel;

import br.ufpb.mercadinho.excecao.RegraDeNegocioException;

/**
 * Identidade visual da tela de caixa: cores, fontes e componentes prontos.
 * Tudo em Swing puro (nenhuma biblioteca externa).
 *
 * Regras de desenho seguidas (comuns em sistemas de PDV):
 *   - letras grandes e alto contraste, para ler de longe e com pressa;
 *   - cor só com significado: verde = sucesso/pago, âmbar = atenção,
 *     vermelho = erro/cancelado, azul = informação/aberto;
 *   - números de dinheiro alinhados à direita.
 */
public final class TemaCaixa {

    public static final Color FUNDO = new Color(0xEEF1F4);
    public static final Color SUPERFICIE = Color.WHITE;
    public static final Color BORDA = new Color(0xD5DBE1);
    public static final Color TEXTO = new Color(0x1E293B);
    public static final Color TEXTO_SUAVE = new Color(0x64748B);
    public static final Color MARCA = new Color(0x0E4D33);
    public static final Color MARCA_CLARA = new Color(0xA7F3D0);
    public static final Color VERDE = new Color(0x15803D);
    public static final Color VERDE_FUNDO = new Color(0xDCFCE7);
    public static final Color AZUL = new Color(0x1D4ED8);
    public static final Color AZUL_FUNDO = new Color(0xDBEAFE);
    public static final Color AMBAR = new Color(0xB45309);
    public static final Color AMBAR_FUNDO = new Color(0xFEF3C7);
    public static final Color VERMELHO = new Color(0xB91C1C);
    public static final Color VERMELHO_FUNDO = new Color(0xFEE2E2);
    public static final Color CINZA_FUNDO = new Color(0xE2E8F0);
    public static final Color VISOR = new Color(0x0B1A12);
    public static final Color VISOR_TEXTO = new Color(0x4ADE80);
    public static final Color ESCURO = new Color(0x1E293B);
    public static final Color CABECALHO_TABELA = new Color(0x334155);
    public static final Color LINHA_ALTERNADA = new Color(0xF8FAFC);

    private TemaCaixa() {
    }

    /** Chamar uma vez, antes de criar as telas. */
    public static void aplicarPadroes() {
        UIManager.put("swing.boldMetal", Boolean.FALSE);
        UIManager.put("OptionPane.messageFont", fonte(15));
        UIManager.put("OptionPane.buttonFont", fonteNegrito(14));
        UIManager.put("Label.font", fonte(14));
        UIManager.put("TextField.font", fonte(15));
        UIManager.put("ComboBox.font", fonte(15));
        UIManager.put("CheckBox.font", fonte(14));
        UIManager.put("Button.font", fonteNegrito(14));
        // Botões das perguntas sempre em português, qualquer que seja o idioma do sistema.
        UIManager.put("OptionPane.okButtonText", "OK");
        UIManager.put("OptionPane.cancelButtonText", "Cancelar");
        UIManager.put("OptionPane.yesButtonText", "Sim");
        UIManager.put("OptionPane.noButtonText", "Não");
    }

    // ------------------------------------------------------------------
    // Fontes e rótulos
    // ------------------------------------------------------------------

    public static Font fonte(int tamanho) {
        return new Font(Font.SANS_SERIF, Font.PLAIN, tamanho);
    }

    public static Font fonteNegrito(int tamanho) {
        return new Font(Font.SANS_SERIF, Font.BOLD, tamanho);
    }

    /** Fonte de "visor" de caixa (números com largura fixa). */
    public static Font fonteVisor(int tamanho) {
        return new Font(Font.MONOSPACED, Font.BOLD, tamanho);
    }

    public static JLabel rotulo(String texto, Font fonte, Color cor) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setFont(fonte);
        rotulo.setForeground(cor);
        return rotulo;
    }

    // ------------------------------------------------------------------
    // Cores por status (pedido, cobrança, estoque)
    // ------------------------------------------------------------------

    public static Color corDoStatus(String texto) {
        if (texto == null) {
            return null;
        }
        switch (texto) {
            case "ABERTO":
                return AZUL;
            case "CONFIRMADO":
            case "PENDENTE":
            case "Repor":
                return AMBAR;
            case "FINALIZADO":
            case "PAGA":
                return VERDE;
            case "CANCELADO":
            case "CANCELADA":
                return VERMELHO;
            default:
                return null;
        }
    }

    private static Color fundoDoStatus(String texto) {
        Color cor = corDoStatus(texto);
        if (cor == AZUL) {
            return AZUL_FUNDO;
        }
        if (cor == AMBAR) {
            return AMBAR_FUNDO;
        }
        if (cor == VERDE) {
            return VERDE_FUNDO;
        }
        if (cor == VERMELHO) {
            return VERMELHO_FUNDO;
        }
        return CINZA_FUNDO;
    }

    /** Etiqueta colorida de status (ex.: ABERTO em azul). */
    public static JLabel selo() {
        JLabel selo = new JLabel(" ");
        selo.setOpaque(true);
        selo.setFont(fonteNegrito(13));
        selo.setBorder(new EmptyBorder(6, 14, 6, 14));
        return selo;
    }

    public static void pintarSelo(JLabel selo, String texto) {
        Color cor = corDoStatus(texto);
        selo.setText(texto);
        selo.setForeground(cor == null ? TEXTO_SUAVE : cor);
        selo.setBackground(fundoDoStatus(texto));
    }

    public static Color misturar(Color a, Color b, double proporcaoDeB) {
        double p = Math.max(0, Math.min(1, proporcaoDeB));
        return new Color(
                (int) Math.round(a.getRed() * (1 - p) + b.getRed() * p),
                (int) Math.round(a.getGreen() * (1 - p) + b.getGreen() * p),
                (int) Math.round(a.getBlue() * (1 - p) + b.getBlue() * p));
    }

    // ------------------------------------------------------------------
    // Componentes
    // ------------------------------------------------------------------

    /** Campo de texto grande; a borda fica verde quando está com o foco. */
    public static JTextField campo(int tamanhoDaFonte) {
        JTextField campo = new JTextField();
        campo.setFont(fonte(tamanhoDaFonte));
        campo.setForeground(TEXTO);
        campo.setBorder(bordaDeCampo(BORDA));
        campo.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                campo.setBorder(bordaDeCampo(VERDE));
                campo.selectAll();
            }

            @Override
            public void focusLost(FocusEvent e) {
                campo.setBorder(bordaDeCampo(BORDA));
            }
        });
        return campo;
    }

    private static Border bordaDeCampo(Color cor) {
        return new CompoundBorder(new LineBorder(cor, 2, true), new EmptyBorder(6, 10, 6, 10));
    }

    /** Executa a ação a cada letra digitada no campo. */
    public static void aoDigitar(JTextField campo, Runnable acao) {
        campo.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                acao.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                acao.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                acao.run();
            }
        });
    }

    public static Botao botao(String texto, Color fundo) {
        return new Botao(texto, fundo, Color.WHITE, false);
    }

    public static Botao botaoContorno(String texto, Color corDoTexto) {
        return new Botao(texto, SUPERFICIE, corDoTexto, true);
    }

    /** Botão "chapado" com cantos arredondados (não depende do visual do sistema). */
    public static class Botao extends JButton {

        private final Color fundo;
        private final boolean contorno;

        Botao(String texto, Color fundo, Color corDoTexto, boolean contorno) {
            super(texto);
            this.fundo = fundo;
            this.contorno = contorno;
            setForeground(corDoTexto);
            setFont(fonteNegrito(15));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setFocusable(false);   // o foco do teclado fica sempre no campo de código
            setBorder(new EmptyBorder(10, 18, 10, 18));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color cor = fundo;
            if (!isEnabled()) {
                cor = CINZA_FUNDO;
            } else if (getModel().isPressed()) {
                cor = misturar(fundo, Color.BLACK, 0.18);
            } else if (getModel().isRollover()) {
                cor = misturar(fundo, Color.BLACK, 0.08);
            }
            g2.setColor(cor);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            if (contorno && isEnabled()) {
                g2.setColor(BORDA);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static Cartao cartao(LayoutManager layout) {
        return new Cartao(layout, SUPERFICIE, BORDA);
    }

    /** Painel branco com cantos arredondados (os "cartões" da tela). */
    public static class Cartao extends JPanel {

        private final Color fundo;
        private final Color borda;

        public Cartao(LayoutManager layout, Color fundo, Color borda) {
            super(layout);
            this.fundo = fundo;
            this.borda = borda;
            setOpaque(false);
            setBorder(new EmptyBorder(16, 18, 16, 18));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fundo);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            if (borda != null) {
                g2.setColor(borda);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Tabela com linhas altas, listras alternadas, cabeçalho escuro e
     * status coloridos. As colunas indicadas ficam alinhadas à direita (valores).
     */
    public static JTable tabela(TableModel modelo, int... colunasADireita) {
        Set<Integer> direita = new HashSet<>();
        for (int coluna : colunasADireita) {
            direita.add(coluna);
        }

        JTable tabela = new JTable(modelo);
        tabela.setFont(fonte(15));
        tabela.setRowHeight(34);
        tabela.setShowGrid(false);
        tabela.setIntercellSpacing(new Dimension(0, 0));
        tabela.setSelectionBackground(VERDE_FUNDO);
        tabela.setSelectionForeground(TEXTO);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setFillsViewportHeight(true);
        tabela.setBackground(SUPERFICIE);

        tabela.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean selecionada,
                                                           boolean foco, int linha, int coluna) {
                super.getTableCellRendererComponent(t, valor, selecionada, false, linha, coluna);
                setHorizontalAlignment(direita.contains(t.convertColumnIndexToModel(coluna)) ? RIGHT : LEFT);
                setBorder(new EmptyBorder(0, 12, 0, 12));
                Color corDoStatus = valor == null ? null : corDoStatus(valor.toString());
                setForeground(corDoStatus == null ? TEXTO : corDoStatus);
                setFont(corDoStatus == null ? fonte(15) : fonteNegrito(14));
                if (!selecionada) {
                    setBackground(linha % 2 == 0 ? SUPERFICIE : LINHA_ALTERNADA);
                }
                return this;
            }
        });

        JTableHeader cabecalho = new JTableHeader(tabela.getColumnModel()) {
            @Override
            public Dimension getPreferredSize() {
                Dimension tamanho = super.getPreferredSize();
                tamanho.height = 38;
                return tamanho;
            }
        };
        cabecalho.setReorderingAllowed(false);
        cabecalho.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean selecionada,
                                                           boolean foco, int linha, int coluna) {
                super.getTableCellRendererComponent(t, valor, false, false, linha, coluna);
                setOpaque(true);
                setBackground(CABECALHO_TABELA);
                setForeground(Color.WHITE);
                setFont(fonteNegrito(13));
                setBorder(new EmptyBorder(0, 12, 0, 12));
                setHorizontalAlignment(direita.contains(t.convertColumnIndexToModel(coluna)) ? RIGHT : LEFT);
                return this;
            }
        });
        tabela.setTableHeader(cabecalho);
        return tabela;
    }

    public static JScrollPane rolagem(JTable tabela) {
        JScrollPane rolagem = new JScrollPane(tabela);
        rolagem.setBorder(new LineBorder(BORDA, 1));
        rolagem.getViewport().setBackground(SUPERFICIE);
        return rolagem;
    }

    // ------------------------------------------------------------------
    // Formulários e perguntas
    // ------------------------------------------------------------------

    /** Formulário simples: um rótulo e um campo por linha. */
    public static JPanel formulario(String[] rotulos, JComponent[] campos) {
        JPanel painel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 4, 6, 4);
        c.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < rotulos.length; i++) {
            c.gridy = i;
            c.gridx = 0;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            painel.add(rotulo(rotulos[i], fonteNegrito(14), TEXTO), c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            campos[i].setPreferredSize(new Dimension(300, campos[i].getPreferredSize().height));
            painel.add(campos[i], c);
        }
        return painel;
    }

    /**
     * Mostra o conteúdo com OK / Cancelar. Se o usuário cancelar, lança
     * {@link Cancelado} (quem chamou simplesmente para o que estava fazendo).
     */
    public static void perguntar(Component pai, String titulo, JComponent conteudo, JComponent focoInicial) {
        focarAoAbrir(focoInicial);
        int resposta = JOptionPane.showConfirmDialog(pai, conteudo, titulo,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (resposta != JOptionPane.OK_OPTION) {
            throw new Cancelado();
        }
    }

    /** Coloca o cursor no componente assim que a janela dele aparecer. */
    public static void focarAoAbrir(JComponent componente) {
        componente.addAncestorListener(new AncestorListener() {
            @Override
            public void ancestorAdded(AncestorEvent e) {
                SwingUtilities.invokeLater(componente::requestFocusInWindow);
                componente.removeAncestorListener(this);
            }

            @Override
            public void ancestorRemoved(AncestorEvent e) {
            }

            @Override
            public void ancestorMoved(AncestorEvent e) {
            }
        });
    }

    /** O usuário desistiu de uma pergunta (clicou em Cancelar ou fechou a janela). */
    public static class Cancelado extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    // ------------------------------------------------------------------
    // Conversão do que foi digitado
    // ------------------------------------------------------------------

    /** "12,50", "12.50", "1.234,56" ou "12" -> centavos. Recusa negativos, letras e mais de 2 casas. */
    public static long paraCentavos(String texto) {
        String t = texto == null ? "" : texto.replace("R$", "").trim();
        if (t.contains(",")) {
            t = t.replace(".", "").replace(',', '.');
        }
        if (!t.matches("\\d{1,9}(\\.\\d{1,2})?")) {
            throw new RegraDeNegocioException("Valor inválido: \"" + texto + "\". Use o formato 12,50.");
        }
        return new BigDecimal(t).movePointRight(2).longValueExact();
    }

    public static int paraInteiro(String texto, String nomeDoCampo) {
        String t = texto == null ? "" : texto.trim();
        if (!t.matches("\\d{1,6}")) {
            throw new RegraDeNegocioException("Valor inválido em \"" + nomeDoCampo
                    + "\": digite um número inteiro (ex.: 3).");
        }
        return Integer.parseInt(t);
    }

    /** 10488 -> "104,88" (para preencher campos de valor). */
    public static String paraTextoDeValor(long centavos) {
        return String.format("%d,%02d", centavos / 100, centavos % 100);
    }
}
