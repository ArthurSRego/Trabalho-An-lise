package br.ufpb.mercadinho;

import br.ufpb.mercadinho.controlador.MercadinhoController;
import br.ufpb.mercadinho.dominio.valor.Dinheiro;
import br.ufpb.mercadinho.dominio.desconto.CatalogoDescontos;
import br.ufpb.mercadinho.dominio.desconto.DescontoPercentual;
import br.ufpb.mercadinho.dominio.desconto.DescontoValorFixo;
import br.ufpb.mercadinho.dominio.desconto.SemDesconto;
import br.ufpb.mercadinho.excecao.PersistenciaException;
import br.ufpb.mercadinho.persistencia.*;
import br.ufpb.mercadinho.repositorio.CobrancaRepositorio;
import br.ufpb.mercadinho.repositorio.PedidoRepositorio;
import br.ufpb.mercadinho.repositorio.ProdutoRepositorio;
import br.ufpb.mercadinho.repositorio.UsuarioRepositorio;
import br.ufpb.mercadinho.servico.MercadinhoFacade;
import br.ufpb.mercadinho.servico.PedidoService;
import br.ufpb.mercadinho.servico.ProdutoService;
import br.ufpb.mercadinho.servico.observador.CentralDeNotificacoes;
import br.ufpb.mercadinho.visao.AvisosNoConsole;
import br.ufpb.mercadinho.visao.ConsoleView;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Scanner;

public class Main {

    private static final String ARQUIVO_DE_DADOS = "dados/mercadinho.txt";

    public static void main(String[] args) {
        // (0) Opção para voltar à situação inicial (útil para repetir a demonstração).
        if (args.length > 0 && args[0].equals("--resetar")) {
            try {
                Files.deleteIfExists(Paths.get(ARQUIVO_DE_DADOS));
                System.out.println("Dados apagados. Os dados fictícios iniciais serão recriados.");
            } catch (IOException e) {
                System.out.println("Não foi possível apagar " + ARQUIVO_DE_DADOS + ": " + e.getMessage());
                return;
            }
        }

        // (1) PERSISTÊNCIA - SINGLETON: uma única "conexão" com o arquivo de dados.
        BancoDeDados banco = BancoDeDados.getInstancia();
        try {
            banco.conectar(ARQUIVO_DE_DADOS);
        } catch (PersistenciaException e) {
            System.out.println("Não foi possível abrir os dados: " + e.getMessage());
            System.out.println("Causa: " + e.getCause());
            System.out.println("Dica: rode com --resetar para recriar os dados iniciais.");
            return;
        }

        CatalogoDescontos catalogo = criarCatalogoDeDescontos();



        UsuarioRepositorio usuarios = new UsuarioRepositorioArquivo(banco);
        ProdutoRepositorio produtos = new ProdutoRepositorioArquivo(banco);
        PedidoRepositorio pedidos = new PedidoRepositorioArquivo(banco, catalogo);
        CobrancaRepositorio cobrancas = new CobrancaRepositorioArquivo(banco);

        DadosIniciais.carregarSeNecessario(banco, usuarios, produtos);

        ConsoleView view = new ConsoleView(new Scanner(System.in));
        CentralDeNotificacoes notificacoes = new CentralDeNotificacoes();
        AvisosNoConsole avisos = new AvisosNoConsole(view);
        notificacoes.inscreverObservadorDePedido(avisos);
        notificacoes.inscreverObservadorDeEstoque(avisos);

        ProdutoService produtoService = new ProdutoService(produtos, banco, notificacoes);
        PedidoService pedidoService = new PedidoService(pedidos, produtos, cobrancas, banco, catalogo, notificacoes);

        MercadinhoFacade facade = new MercadinhoFacade(usuarios, produtoService, pedidoService, catalogo);

        System.out.println("Dados em: " + banco.getArquivo().toAbsolutePath());
        MercadinhoController controlador = new MercadinhoController(facade, view);
        controlador.iniciar();
    }

    private static CatalogoDescontos criarCatalogoDeDescontos() {
        CatalogoDescontos catalogo = new CatalogoDescontos();
        catalogo.registrar(new SemDesconto());
        catalogo.registrar(new DescontoPercentual("PERC5", 5));
        catalogo.registrar(new DescontoPercentual("PERC10", 10));
        catalogo.registrar(new DescontoValorFixo("FIXO5", new Dinheiro(500)));
        return catalogo;
    }
}
