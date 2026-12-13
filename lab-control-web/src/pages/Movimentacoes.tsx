import { useEffect, useState, type FormEvent } from 'react';
import api from '../services/api';
import type { LoteDTO, MovimentacaoDTO, ProdutoDTO } from '../types/types';
import { extrairErro, formatDate, formatDateTime } from '../utils/utils';

type Tipo = 'ENTRADA' | 'SAIDA' | 'DESCARTE';

export default function Movimentacoes() {
  const [movimentacoes, setMovimentacoes] = useState<MovimentacaoDTO[]>([]);
  const [produtos, setProdutos] = useState<ProdutoDTO[]>([]);
  const [lotes, setLotes] = useState<LoteDTO[]>([]);
  const [filtroProdutoId, setFiltroProdutoId] = useState(0);
  const [filtroTipo, setFiltroTipo] = useState('');
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState('');
  const [mensagem, setMensagem] = useState('');

  const [tipo, setTipo] = useState<Tipo>('ENTRADA');
  const [produtoId, setProdutoId] = useState(0);
  const [loteId, setLoteId] = useState(0);
  const [quantidade, setQuantidade] = useState('');
  const [dataValidade, setDataValidade] = useState('');
  const [salvando, setSalvando] = useState(false);
  const [formErro, setFormErro] = useState('');

  const carregar = async () => {
    setCarregando(true);
    setErro('');
    try {
      const params: Record<string, string | number> = {};
      if (filtroProdutoId) params.produtoId = filtroProdutoId;
      if (filtroTipo) params.tipo = filtroTipo;

      const [resMovimentacoes, resProdutos] = await Promise.all([
        api.get<MovimentacaoDTO[]>('/movimentacoes', { params }),
        api.get<ProdutoDTO[]>('/produtos'),
      ]);
      setMovimentacoes(resMovimentacoes.data);
      setProdutos(resProdutos.data);
    } catch {
      setErro('Não foi possível carregar as movimentações.');
    } finally {
      setCarregando(false);
    }
  };

  useEffect(() => {
    carregar();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [filtroProdutoId, filtroTipo]);

  const carregarLotes = async (id: number, novoTipo: Tipo = tipo) => {
    if (!id) {
      setLotes([]);
      return;
    }
    try {
      const response = await api.get<LoteDTO[]>('/lotes', { params: { produtoId: id } });
      const comEstoque = response.data.filter((lote) => lote.quantidade > 0);
      setLotes(novoTipo === 'DESCARTE' ? comEstoque : comEstoque.filter((lote) => !lote.vencido));
    } catch {
      setLotes([]);
    }
  };

  const selecionarTipo = (novoTipo: Tipo) => {
    setTipo(novoTipo);
    setFormErro('');
    setMensagem('');
    setLoteId(0);
    if (novoTipo === 'ENTRADA') {
      setLotes([]);
    } else if (produtoId) {
      carregarLotes(produtoId, novoTipo);
    }
  };

  const selecionarProduto = (id: number) => {
    setProdutoId(id);
    setLoteId(0);
    if (tipo === 'SAIDA' || tipo === 'DESCARTE') {
      carregarLotes(id);
    }
  };

  const registrar = async (e: FormEvent) => {
    e.preventDefault();
    const qtd = Number(quantidade);

    if (!produtoId) {
      setFormErro('Selecione o produto.');
      return;
    }
    if (!quantidade || Number.isNaN(qtd) || qtd <= 0) {
      setFormErro('Informe uma quantidade válida.');
      return;
    }
    if (tipo !== 'ENTRADA' && !loteId) {
      setFormErro('Selecione o lote.');
      return;
    }

    setSalvando(true);
    setFormErro('');
    setMensagem('');
    try {
      if (tipo === 'ENTRADA') {
        await api.post('/movimentacoes/entrada', {
          produtoId,
          quantidade: qtd,
          dataValidade: dataValidade || null,
        });
      } else if (tipo === 'SAIDA') {
        await api.post('/movimentacoes/saida', { produtoId, loteId, quantidade: qtd });
      } else {
        await api.post('/movimentacoes/descarte', { produtoId, loteId, quantidade: qtd });
      }
      setQuantidade('');
      setDataValidade('');
      setLoteId(0);
      setMensagem(
        tipo === 'ENTRADA'
          ? 'Entrada registrada com sucesso.'
          : tipo === 'SAIDA'
            ? 'Saída registrada com sucesso.'
            : 'Descarte registrado com sucesso.',
      );
      if (tipo !== 'ENTRADA') {
        await carregarLotes(produtoId);
      }
      await carregar();
    } catch (err) {
      setFormErro(extrairErro(err, 'Não foi possível registrar a movimentação.'));
    } finally {
      setSalvando(false);
    }
  };

  return (
    <div className="page">
      <div className="page-header">
        <h1>Movimentações</h1>
        <button className="btn-secondary" onClick={carregar}>
          Atualizar
        </button>
      </div>

      {erro && <div className="banner-erro">{erro}</div>}

      <section className="section">
        <h2>Registrar movimentação</h2>

        <div className="segmented">
          <button
            type="button"
            className={tipo === 'ENTRADA' ? 'active' : ''}
            onClick={() => selecionarTipo('ENTRADA')}
          >
            Entrada
          </button>
          <button
            type="button"
            className={tipo === 'SAIDA' ? 'active' : ''}
            onClick={() => selecionarTipo('SAIDA')}
          >
            Saída
          </button>
          <button
            type="button"
            className={tipo === 'DESCARTE' ? 'active' : ''}
            onClick={() => selecionarTipo('DESCARTE')}
          >
            Descarte
          </button>
        </div>

        <form className="form-movimentacao" onSubmit={registrar}>
          <div className="form-grid">
            <div className="campo">
              <label htmlFor="mov-produto">Produto</label>
              <select
                id="mov-produto"
                value={produtoId}
                onChange={(e) => selecionarProduto(Number(e.target.value))}
              >
                <option value={0} disabled>
                  Selecione...
                </option>
                {produtos.map((produto) => (
                  <option key={produto.id} value={produto.id}>
                    {produto.nome}
                  </option>
                ))}
              </select>
            </div>

            {tipo !== 'ENTRADA' && (
              <div className="campo">
                <label htmlFor="mov-lote">Lote</label>
                <select
                  id="mov-lote"
                  value={loteId}
                  onChange={(e) => setLoteId(Number(e.target.value))}
                  disabled={!produtoId}
                >
                  <option value={0} disabled>
                    Selecione...
                  </option>
                  {lotes.map((lote) => (
                    <option key={lote.id} value={lote.id}>
                      {lote.dataValidade ? formatDate(lote.dataValidade) : 'Sem validade'} — {lote.quantidade} un
                    </option>
                  ))}
                </select>
              </div>
            )}

            <div className="campo">
              <label htmlFor="mov-quantidade">Quantidade</label>
              <input
                id="mov-quantidade"
                type="number"
                min="1"
                value={quantidade}
                onChange={(e) => setQuantidade(e.target.value)}
              />
            </div>

            {tipo === 'ENTRADA' && (
              <div className="campo">
                <label htmlFor="mov-validade">Validade (opcional)</label>
                <input
                  id="mov-validade"
                  type="date"
                  value={dataValidade}
                  onChange={(e) => setDataValidade(e.target.value)}
                />
              </div>
            )}
          </div>

          {formErro && <p className="form-error">{formErro}</p>}
          {mensagem && <p className="form-success">{mensagem}</p>}

          <div className="form-actions">
            <button type="submit" className="btn-primary btn-add" disabled={salvando}>
              {salvando ? 'Registrando...' : 'Registrar'}
            </button>
          </div>
        </form>
      </section>

      <section className="section">
        <h2>Histórico de movimentações</h2>

        <div className="filter-bar">
          <select
            value={filtroProdutoId}
            onChange={(e) => setFiltroProdutoId(Number(e.target.value))}
          >
            <option value={0}>Todos os produtos</option>
            {produtos.map((produto) => (
              <option key={produto.id} value={produto.id}>
                {produto.nome}
              </option>
            ))}
          </select>
          <select value={filtroTipo} onChange={(e) => setFiltroTipo(e.target.value)}>
            <option value="">Todos os tipos</option>
            <option value="ENTRADA">Entrada</option>
            <option value="SAIDA">Saída</option>
            <option value="DESCARTE">Descarte</option>
          </select>
        </div>

        {carregando ? (
          <div className="app-loading">Carregando movimentações...</div>
        ) : (
          <div className="table-wrapper">
            <table>
              <thead>
                <tr>
                  <th>Data</th>
                  <th>Tipo</th>
                  <th>Produto</th>
                  <th>Quantidade</th>
                  <th>Lote</th>
                  <th>Usuário</th>
                </tr>
              </thead>
              <tbody>
                {movimentacoes.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="empty-cell">Nenhuma movimentação encontrada.</td>
                  </tr>
                ) : (
                  movimentacoes.map((movimentacao) => (
                    <tr key={movimentacao.id}>
                      <td>{formatDateTime(movimentacao.data)}</td>
                      <td>
                        <span
                          className={`badge ${
                            movimentacao.tipo === 'ENTRADA'
                              ? 'badge-ok'
                              : movimentacao.tipo === 'SAIDA'
                                ? 'badge-repor'
                                : 'badge-vencido'
                          }`}
                        >
                          {movimentacao.tipo}
                        </span>
                      </td>
                      <td>{movimentacao.produtoNome}</td>
                      <td>{movimentacao.quantidade}</td>
                      <td>{movimentacao.loteId ?? '—'}</td>
                      <td>{movimentacao.usuarioEmail ?? '—'}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}
