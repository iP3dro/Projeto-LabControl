import { useEffect, useState, type FormEvent } from 'react';
import api from '../services/api';
import type { Categoria, LoteDTO, ProdutoDTO } from '../types/types';
import { extrairErro, formatDate, statusOf } from '../utils/utils';
import Modal from '../components/Modal';

interface ProdutoForm {
  nome: string;
  categoriaId: number;
  quantidadeMinima: string;
}

const formVazio: ProdutoForm = {
  nome: '',
  categoriaId: 0,
  quantidadeMinima: '',
};

export default function Produtos() {
  const [produtos, setProdutos] = useState<ProdutoDTO[]>([]);
  const [categorias, setCategorias] = useState<Categoria[]>([]);
  const [busca, setBusca] = useState('');
  const [categoriaFiltro, setCategoriaFiltro] = useState(0);
  const [incluirInativos, setIncluirInativos] = useState(false);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState('');

  const [modalAberta, setModalAberta] = useState(false);
  const [editando, setEditando] = useState<ProdutoDTO | null>(null);
  const [form, setForm] = useState<ProdutoForm>(formVazio);
  const [salvando, setSalvando] = useState(false);
  const [formErro, setFormErro] = useState('');

  const [lotesProduto, setLotesProduto] = useState<ProdutoDTO | null>(null);
  const [lotes, setLotes] = useState<LoteDTO[]>([]);
  const [lotesCarregando, setLotesCarregando] = useState(false);

  const carregar = async () => {
    setCarregando(true);
    setErro('');
    try {
      const params: Record<string, string | number | boolean> = { incluirInativos };
      if (busca.trim()) params.busca = busca.trim();
      if (categoriaFiltro) params.categoriaId = categoriaFiltro;

      const [resProdutos, resCategorias] = await Promise.all([
        api.get<ProdutoDTO[]>('/produtos', { params }),
        api.get<Categoria[]>('/categorias'),
      ]);
      setProdutos(resProdutos.data);
      setCategorias(resCategorias.data);
    } catch {
      setErro('Não foi possível carregar os produtos.');
    } finally {
      setCarregando(false);
    }
  };

  useEffect(() => {
    const timeout = setTimeout(() => carregar(), busca ? 300 : 0);
    return () => clearTimeout(timeout);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [busca, categoriaFiltro, incluirInativos]);

  const abrirNovo = () => {
    setEditando(null);
    setForm({ ...formVazio, categoriaId: categorias[0]?.id ?? 0 });
    setFormErro('');
    setModalAberta(true);
  };

  const abrirEdicao = (produto: ProdutoDTO) => {
    setEditando(produto);
    setForm({
      nome: produto.nome,
      categoriaId: produto.categoria?.id ?? 0,
      quantidadeMinima: String(produto.quantidadeMinima),
    });
    setFormErro('');
    setModalAberta(true);
  };

  const fecharModal = () => {
    setModalAberta(false);
    setEditando(null);
    setForm(formVazio);
    setFormErro('');
  };

  const abrirLotes = async (produto: ProdutoDTO) => {
    setLotesProduto(produto);
    setLotes([]);
    setLotesCarregando(true);
    try {
      const response = await api.get<LoteDTO[]>('/lotes', { params: { produtoId: produto.id } });
      setLotes(response.data);
    } catch {
      setLotes([]);
    } finally {
      setLotesCarregando(false);
    }
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    const nome = form.nome.trim();
    const quantidadeMinima = Number(form.quantidadeMinima);

    if (!nome) {
      setFormErro('Informe o nome do produto.');
      return;
    }
    if (!form.categoriaId) {
      setFormErro('Selecione uma categoria.');
      return;
    }
    if (form.quantidadeMinima === '' || Number.isNaN(quantidadeMinima) || quantidadeMinima < 0) {
      setFormErro('Informe uma quantidade mínima válida.');
      return;
    }

    const payload = { nome, quantidadeMinima, categoriaId: form.categoriaId };

    setSalvando(true);
    setFormErro('');
    try {
      if (editando) {
        await api.put(`/produtos/${editando.id}`, payload);
      } else {
        await api.post('/produtos', payload);
      }
      fecharModal();
      await carregar();
    } catch (err) {
      setFormErro(extrairErro(err, 'Não foi possível salvar o produto.'));
    } finally {
      setSalvando(false);
    }
  };

  const alternarStatus = async (produto: ProdutoDTO) => {
    try {
      await api.patch(`/produtos/${produto.id}/status`, { ativo: !produto.ativo });
      await carregar();
    } catch (err) {
      setErro(extrairErro(err, 'Não foi possível alterar o produto.'));
    }
  };

  const excluir = async (produto: ProdutoDTO) => {
    if (!window.confirm(`Excluir o produto "${produto.nome}"? Esta ação não pode ser desfeita.`)) return;
    try {
      await api.delete(`/produtos/${produto.id}`);
      await carregar();
    } catch (err) {
      setErro(extrairErro(err, 'Não foi possível excluir o produto.'));
    }
  };

  const descartarLote = async (lote: LoteDTO) => {
    if (!window.confirm(`Descartar o lote #${lote.id} (${lote.quantidade} un)? Esta ação será registrada no histórico.`)) {
      return;
    }
    try {
      await api.post('/movimentacoes/descarte', { produtoId: lote.produtoId, loteId: lote.id });
      await abrirLotes(lotesProduto!);
    } catch (err) {
      setErro(extrairErro(err, 'Não foi possível descartar o lote.'));
    }
  };

  return (
    <div className="page">
      <div className="page-header">
        <h1>Produtos</h1>
        <button className="btn-primary btn-add" onClick={abrirNovo}>
          Novo Produto
        </button>
      </div>

      {erro && <div className="banner-erro">{erro}</div>}

      <div className="filter-bar">
        <input
          type="search"
          placeholder="Buscar produto..."
          value={busca}
          onChange={(e) => setBusca(e.target.value)}
        />
        <select
          value={categoriaFiltro}
          onChange={(e) => setCategoriaFiltro(Number(e.target.value))}
        >
          <option value={0}>Todas as categorias</option>
          {categorias.map((categoria) => (
            <option key={categoria.id} value={categoria.id}>
              {categoria.nome}
            </option>
          ))}
        </select>
        <label className="checkbox">
          <input
            type="checkbox"
            checked={incluirInativos}
            onChange={(e) => setIncluirInativos(e.target.checked)}
          />
          Mostrar inativos
        </label>
      </div>

      {carregando ? (
        <div className="app-loading">Carregando produtos...</div>
      ) : (
        <section className="section">
          <div className="table-wrapper">
            <table>
              <thead>
                <tr>
                  <th>Produto</th>
                  <th>Categoria</th>
                  <th>Estoque Atual</th>
                  <th>Mínimo</th>
                  <th>Próxima Validade</th>
                  <th>Status</th>
                  <th className="col-acoes">Ações</th>
                </tr>
              </thead>
              <tbody>
                {produtos.length === 0 ? (
                  <tr>
                    <td colSpan={7} className="empty-cell">Nenhum produto encontrado.</td>
                  </tr>
                ) : (
                  produtos.map((produto) => {
                    const status = statusOf(produto.quantidadeAtual, produto.quantidadeMinima);
                    return (
                      <tr key={produto.id}>
                        <td>{produto.nome}</td>
                        <td>{produto.categoria?.nome ?? '—'}</td>
                        <td>{produto.quantidadeAtual}</td>
                        <td>{produto.quantidadeMinima}</td>
                        <td>{formatDate(produto.dataValidade)}</td>
                        <td>
                          {!produto.ativo ? (
                            <span className="badge badge-muted">Inativo</span>
                          ) : (
                            <span className={`badge ${status === 'REPOR' ? 'badge-repor' : 'badge-ok'}`}>
                              {status}
                            </span>
                          )}
                        </td>
                        <td className="col-acoes">
                          <div className="acoes">
                            <button className="btn-acao" onClick={() => abrirLotes(produto)}>
                              Lotes
                            </button>
                            <button className="btn-acao" onClick={() => abrirEdicao(produto)}>
                              Editar
                            </button>
                            <button
                              className={`btn-acao ${produto.ativo ? 'btn-acao-danger' : ''}`}
                              onClick={() => alternarStatus(produto)}
                            >
                              {produto.ativo ? 'Desativar' : 'Ativar'}
                            </button>
                            <button className="btn-acao btn-acao-danger" onClick={() => excluir(produto)}>
                              Excluir
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })
                )}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {modalAberta && (
        <Modal title={editando ? 'Editar Produto' : 'Novo Produto'} onClose={fecharModal}>
          <form onSubmit={handleSubmit}>
            <label htmlFor="produto-nome">Nome</label>
            <input
              id="produto-nome"
              type="text"
              placeholder="Ex.: Álcool etílico"
              value={form.nome}
              onChange={(e) => setForm({ ...form, nome: e.target.value })}
              autoFocus
            />

            <label htmlFor="produto-categoria">Categoria</label>
            <select
              id="produto-categoria"
              value={form.categoriaId}
              onChange={(e) => setForm({ ...form, categoriaId: Number(e.target.value) })}
            >
              <option value={0} disabled>
                Selecione...
              </option>
              {categorias.map((categoria) => (
                <option key={categoria.id} value={categoria.id}>
                  {categoria.nome}
                </option>
              ))}
            </select>

            <label htmlFor="produto-minimo">Quantidade Mínima</label>
            <input
              id="produto-minimo"
              type="number"
              min="0"
              value={form.quantidadeMinima}
              onChange={(e) => setForm({ ...form, quantidadeMinima: e.target.value })}
            />

            <p className="form-hint">
              O estoque é controlado por movimentações de entrada e saída.
            </p>

            {formErro && <p className="form-error">{formErro}</p>}

            <div className="modal-actions">
              <button type="button" className="btn-secondary" onClick={fecharModal}>
                Cancelar
              </button>
              <button type="submit" className="btn-primary" disabled={salvando}>
                {salvando ? 'Salvando...' : 'Salvar'}
              </button>
            </div>
          </form>
        </Modal>
      )}

      {lotesProduto && (
        <Modal title={`Lotes — ${lotesProduto.nome}`} onClose={() => setLotesProduto(null)}>
          {lotesCarregando ? (
            <div className="app-loading">Carregando lotes...</div>
          ) : (
            <div className="table-wrapper">
              <table>
                <thead>
                  <tr>
                    <th>Lote</th>
                    <th>Quantidade</th>
                    <th>Validade</th>
                    <th>Entrada</th>
                    <th>Situação</th>
                    <th className="col-acoes">Ações</th>
                  </tr>
                </thead>
                <tbody>
                  {lotes.length === 0 ? (
                    <tr>
                      <td colSpan={6} className="empty-cell">Nenhum lote registrado.</td>
                    </tr>
                  ) : (
                    lotes.map((lote) => (
                      <tr key={lote.id}>
                        <td>#{lote.id}</td>
                        <td>{lote.quantidade}</td>
                        <td>{formatDate(lote.dataValidade)}</td>
                        <td>{formatDate(lote.dataEntrada)}</td>
                        <td>
                          {lote.quantidade === 0 ? (
                            <span className="badge badge-muted">Esgotado</span>
                          ) : lote.vencido ? (
                            <span className="badge badge-vencido">Vencido</span>
                          ) : (
                            <span className="badge badge-ok">Disponível</span>
                          )}
                        </td>
                        <td className="col-acoes">
                          {lote.quantidade > 0 && (
                            <button className="btn-acao btn-acao-danger" onClick={() => descartarLote(lote)}>
                              Descartar
                            </button>
                          )}
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          )}
        </Modal>
      )}
    </div>
  );
}
