package br.ufpb.mercadinho.GUI;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import br.ufpb.mercadinho.dominio.valor.Dinheiro;
import br.ufpb.mercadinho.dominio.desconto.CatalogoDescontos;
import br.ufpb.mercadinho.dominio.desconto.DescontoPercentual;
import br.ufpb.mercadinho.dominio.desconto.DescontoValorFixo;
import br.ufpb.mercadinho.dominio.desconto.SemDesconto;
import br.ufpb.mercadinho.DadosIniciais;
import br.ufpb.mercadinho.excecao.PersistenciaException;
import br.ufpb.mercadinho.persistencia.BancoDeDados;
import br.ufpb.mercadinho.persistencia.CobrancaRepositorioArquivo;
import br.ufpb.mercadinho.persistencia.PedidoRepositorioArquivo;
import br.ufpb.mercadinho.persistencia.ProdutoRepositorioArquivo;
import br.ufpb.mercadinho.persistencia.UsuarioRepositorioArquivo;
import br.ufpb.mercadinho.repositorio.CobrancaRepositorio;
import br.ufpb.mercadinho.repositorio.PedidoRepositorio;
import br.ufpb.mercadinho.repositorio.ProdutoRepositorio;
import br.ufpb.mercadinho.repositorio.UsuarioRepositorio;
import br.ufpb.mercadinho.servico.MercadinhoFacade;
import br.ufpb.mercadinho.servico.PedidoService;
import br.ufpb.mercadinho.servico.ProdutoService;
import br.ufpb.mercadinho.servico.observador.CentralDeNotificacoes;

public class MainGrafico {

    private static final String ARQUIVO_DE_DADOS = "dados/mercadinho.txt";

    public static void main(String[] args) {
        // Letras suavizadas (antialias) no Linux/Windows.
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        if (args.length > 0 && args[0].equals("--resetar")) {
            try {
                Files.deleteIfExists(Paths.get(ARQUIVO_DE_DADOS));
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null, "Não foi possível apagar " + ARQUIVO_DE_DADOS + ": " + e.getMessage());
                return;
            }
        }

        // (1) PERSISTÊNCIA - SINGLETON
        BancoDeDados banco = BancoDeDados.getInstancia();
        try {
            banco.conectar(ARQUIVO_DE_DADOS);
        } catch (PersistenciaException e) {
            JOptionPane.showMessageDialog(null, "Não foi possível abrir os dados: " + e.getMessage()
                    + "\nRode com --resetar para recriar os dados iniciais.");
            return;
        }

        // (2) STRATEGY - políticas de desconto
        CatalogoDescontos catalogo = new CatalogoDescontos();
        catalogo.registrar(new SemDesconto());
        catalogo.registrar(new DescontoPercentual("PERC5", 5));
        catalogo.registrar(new DescontoPercentual("PERC10", 10));
        catalogo.registrar(new DescontoValorFixo("FIXO5", new Dinheiro(500)));

        // (3) REPOSITÓRIOS + dados iniciais
        UsuarioRepositorio usuarios = new UsuarioRepositorioArquivo(banco);
        ProdutoRepositorio produtos = new ProdutoRepositorioArquivo(banco);
        PedidoRepositorio pedidos = new PedidoRepositorioArquivo(banco, catalogo);
        CobrancaRepositorio cobrancas = new CobrancaRepositorioArquivo(banco);
        DadosIniciais.carregarSeNecessario(banco, usuarios, produtos);

        // (4) OBSERVER + SERVIÇOS + FACADE
        CentralDeNotificacoes notificacoes = new CentralDeNotificacoes();
        ProdutoService produtoService = new ProdutoService(produtos, banco, notificacoes);
        PedidoService pedidoService = new PedidoService(pedidos, produtos, cobrancas, banco, catalogo, notificacoes);
        MercadinhoFacade facade = new MercadinhoFacade(usuarios, produtoService, pedidoService, catalogo);

        // (5) TELA - o Swing exige que ela seja criada na thread dele.
        SwingUtilities.invokeLater(() -> {
            TemaCaixa.aplicarPadroes();
            TelaCaixa tela = new TelaCaixa(facade);
            notificacoes.inscreverObservadorDePedido(tela);    // OBSERVER
            notificacoes.inscreverObservadorDeEstoque(tela);
            tela.setVisible(true);
            tela.mostrarLogin();
        });
    }
}
