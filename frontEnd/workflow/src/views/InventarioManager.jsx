import React, {useState, useEffect, useContext, useCallback, useMemo} from 'react';
import axios from 'axios';
import {FaChevronLeft, FaChevronRight} from 'react-icons/fa';
import {UserContext} from '../UserProvider';
import {BASE_URL} from '../api/config';
import StatCard from '../components/statCard';

const PAGE_SIZE = 10;

const emptyForm = {
	nombre: '',
	descripcion: '',
	sku: '',
	costoUnitario: '',
	precioVenta: '',
	cantidad: '',
	stockMinimo: '',
	proveedorId: '',
};

const asList = (data) => data?.content ?? data ?? [];

const toNumberOrNull = (value) => {
	if (value === '' || value === null || value === undefined) return null;
	return Number(value);
};

const formatMoney = (value) =>
	Number(value || 0).toLocaleString('es-AR', {style: 'currency', currency: 'ARS', maximumFractionDigits: 0});

const inventoryPayload = (form) => ({
	nombre: form.nombre,
	descripcion: form.descripcion,
	sku: form.sku,
	costoUnitario: toNumberOrNull(form.costoUnitario),
	precioVenta: toNumberOrNull(form.precioVenta),
	cantidad: toNumberOrNull(form.cantidad),
	stockMinimo: toNumberOrNull(form.stockMinimo),
	proveedorId: form.proveedorId ? Number(form.proveedorId) : null,
});

const isLowStock = (item) => {
	const minimum = Number(item.stockMinimo || 0);
	if (minimum <= 0) return false;
	return Number(item.cantidad || 0) < minimum;
};

export default function InventarioManager() {
	const {user} = useContext(UserContext);

	const [items, setItems] = useState([]);
	const [proveedores, setProveedores] = useState([]);
	const [loading, setLoading] = useState(true);
	const [currentPage, setCurrentPage] = useState(0);
	const [editingId, setEditingId] = useState(null);
	const [editForm, setEditForm] = useState({});
	const [showManualForm, setShowManualForm] = useState(false);
	const [formData, setFormData] = useState(emptyForm);
	const [stockAdjustId, setStockAdjustId] = useState(null);
	const [stockAdjustForm, setStockAdjustForm] = useState({delta: '', motivo: ''});

	const fetchInventario = useCallback(async () => {
		try {
			setLoading(true);
			const [itemsRes, proveedoresRes] = await Promise.all([
				axios.get(`${BASE_URL}/api/inventario`, {
					headers: {Authorization: `Bearer ${user.token}`},
				}),
				axios.get(`${BASE_URL}/api/proveedores`, {
					headers: {Authorization: `Bearer ${user.token}`},
				}),
			]);
			setItems(asList(itemsRes.data));
			setProveedores(asList(proveedoresRes.data));
		} catch (err) {
			console.error('Error fetching inventario', err);
		} finally {
			setLoading(false);
		}
	}, [user.token]);

	useEffect(() => {
		fetchInventario();
	}, [fetchInventario]);

	const totalPages = Math.max(1, Math.ceil(items.length / PAGE_SIZE));
	const pagedItems = useMemo(
		() => items.slice(currentPage * PAGE_SIZE, (currentPage + 1) * PAGE_SIZE),
		[items, currentPage],
	);

	useEffect(() => {
		if (currentPage > totalPages - 1) {
			setCurrentPage(Math.max(0, totalPages - 1));
		}
	}, [currentPage, totalPages]);

	const proveedorNombre = (id) =>
		proveedores.find((proveedor) => proveedor.id === id)?.nombre;

	const handleSubmit = async (e) => {
		e.preventDefault();
		try {
			await axios.post(`${BASE_URL}/api/inventario`, inventoryPayload(formData), {
				headers: {Authorization: `Bearer ${user.token}`},
			});
			setFormData(emptyForm);
			setCurrentPage(0);
			fetchInventario();
		} catch {
			alert('Error al guardar producto');
		}
	};

	const handleDesactivar = async (id) => {
		if (!window.confirm('Desactivar este producto?')) return;
		try {
			await axios.patch(`${BASE_URL}/api/inventario/${id}/desactivar`, null, {
				headers: {Authorization: `Bearer ${user.token}`},
			});
			fetchInventario();
		} catch (err) {
			console.error(err);
			alert('No se pudo desactivar el producto.');
		}
	};

	const startEdit = (item) => {
		setEditingId(item.id);
		setEditForm({
			nombre: item.nombre || '',
			descripcion: item.descripcion || '',
			sku: item.sku || '',
			costoUnitario: item.costoUnitario ?? '',
			precioVenta: item.precioVenta ?? '',
			cantidad: item.cantidad ?? '',
			stockMinimo: item.stockMinimo ?? '',
			proveedorId: item.proveedorId ?? '',
		});
	};

	const saveEdit = async (id) => {
		try {
			await axios.put(`${BASE_URL}/api/inventario/${id}`, inventoryPayload(editForm), {
				headers: {Authorization: `Bearer ${user.token}`},
			});
			setEditingId(null);
			fetchInventario();
		} catch {
			alert('Error al guardar');
		}
	};

	const applyStockAdjust = async (id) => {
		const delta = Number(stockAdjustForm.delta);
		const motivo = stockAdjustForm.motivo.trim();
		if (!stockAdjustForm.delta || Number.isNaN(delta) || delta === 0) {
			alert('Ingrese un ajuste de stock distinto de cero');
			return;
		}
		if (!motivo) {
			alert('Ingrese un motivo para el ajuste');
			return;
		}
		try {
			await axios.post(`${BASE_URL}/api/inventario/${id}/ajustar-stock`, {
				delta,
				motivo,
			}, {
				headers: {Authorization: `Bearer ${user.token}`},
			});
			setStockAdjustId(null);
			setStockAdjustForm({delta: '', motivo: ''});
			fetchInventario();
		} catch {
			alert('Error al ajustar stock');
		}
	};

	const skuCount = items.length;
	const lowStockCount = items.filter(isLowStock).length;
	const totalValue = items.reduce(
		(total, item) => total + Number(item.cantidad || 0) * Number(item.costoUnitario || 0),
		0,
	);

	return (
		<div className='fit-view costs-page'>
			<div className='page-header costs-header-row'>
				<h2 className='page-title'>Inventario</h2>
			</div>

			<div className='kpi-grid costs-kpi-row'>
				<StatCard title='SKUs' value={skuCount} borderColor='#00b894' />
				<StatCard title='Bajo Stock Minimo' value={lowStockCount} borderColor='#d63031' />
				<StatCard title='Valor de Inventario' value={formatMoney(totalValue)} borderColor='#636e72' />
			</div>

			<div className='panel manual-entry-panel'>
				<button
					type='button'
					className='button-green manual-entry-disclosure'
					onClick={() => setShowManualForm((visible) => !visible)}
					aria-expanded={showManualForm}
				>
					Agregar
				</button>
				{showManualForm && (
					<form onSubmit={handleSubmit} className='costs-form manual-entry-form'>
						<div className='costs-form-row'>
							<div className='input-group'>
								<label>Nombre</label>
								<input
									type='text'
									value={formData.nombre}
									onChange={(e) => setFormData({...formData, nombre: e.target.value})}
									required
								/>
							</div>
							<div className='input-group'>
								<label>SKU</label>
								<input
									type='text'
									value={formData.sku}
									onChange={(e) => setFormData({...formData, sku: e.target.value})}
								/>
							</div>
						</div>
						<div className='input-group'>
							<label>Descripcion</label>
							<textarea
								rows='3'
								value={formData.descripcion}
								onChange={(e) => setFormData({...formData, descripcion: e.target.value})}
							/>
						</div>
						<div className='costs-form-row'>
							<div className='input-group'>
								<label>Cantidad</label>
								<input
									type='number'
									step='0.01'
									value={formData.cantidad}
									onChange={(e) => setFormData({...formData, cantidad: e.target.value})}
								/>
							</div>
							<div className='input-group'>
								<label>Stock Minimo</label>
								<input
									type='number'
									step='0.01'
									value={formData.stockMinimo}
									onChange={(e) => setFormData({...formData, stockMinimo: e.target.value})}
								/>
							</div>
						</div>
						<div className='costs-form-row'>
							<div className='input-group'>
								<label>Costo Unitario</label>
								<input
									type='number'
									step='0.01'
									value={formData.costoUnitario}
									onChange={(e) => setFormData({...formData, costoUnitario: e.target.value})}
								/>
							</div>
							<div className='input-group'>
								<label>Precio Venta</label>
								<input
									type='number'
									step='0.01'
									value={formData.precioVenta}
									onChange={(e) => setFormData({...formData, precioVenta: e.target.value})}
								/>
							</div>
						</div>
						<div className='input-group'>
							<label>Proveedor (opcional)</label>
							<select
								value={formData.proveedorId}
								onChange={(e) => setFormData({...formData, proveedorId: e.target.value})}
							>
								<option value=''>Sin proveedor</option>
								{proveedores.map((proveedor) => (
									<option key={proveedor.id} value={proveedor.id}>{proveedor.nombre}</option>
								))}
							</select>
						</div>
						<button type='submit' className='button-green'>
							Agregar Producto
						</button>
					</form>
				)}
			</div>

			<div className='panel costs-table-panel'>
				<div className='costs-table-header'>
					<h3 className='card-section-title'>Catalogo de Inventario</h3>
				</div>
				<table className='orders-table mobile-card-table'>
					<thead>
						<tr>
							<th>Nombre</th>
							<th>SKU</th>
							<th>Cantidad</th>
							<th>Stock Min.</th>
							<th>Costo Unit.</th>
							<th>Precio Venta</th>
							<th>Proveedor</th>
							<th>Activo</th>
							<th className='text-center'>Acciones</th>
						</tr>
					</thead>
					<tbody>
						{loading ? (
							<tr><td colSpan='9' className='empty-cell'>Cargando...</td></tr>
						) : pagedItems.length > 0 ? (
							pagedItems.map((item) =>
								editingId === item.id ? (
									<tr key={item.id} className='table-edit-row'>
										<td data-label='Nombre'>
											<input
												type='text'
												value={editForm.nombre}
												onChange={(e) => setEditForm({...editForm, nombre: e.target.value})}
												className='table-edit-input'
											/>
										</td>
										<td data-label='SKU'>
											<input
												type='text'
												value={editForm.sku}
												onChange={(e) => setEditForm({...editForm, sku: e.target.value})}
												className='table-edit-input'
											/>
										</td>
										<td data-label='Cantidad'>
											<input
												type='number'
												step='0.01'
												value={editForm.cantidad}
												onChange={(e) => setEditForm({...editForm, cantidad: e.target.value})}
												className='table-edit-input'
											/>
										</td>
										<td data-label='Stock Min.'>
											<input
												type='number'
												step='0.01'
												value={editForm.stockMinimo}
												onChange={(e) => setEditForm({...editForm, stockMinimo: e.target.value})}
												className='table-edit-input'
											/>
										</td>
										<td data-label='Costo Unit.'>
											<input
												type='number'
												step='0.01'
												value={editForm.costoUnitario}
												onChange={(e) => setEditForm({...editForm, costoUnitario: e.target.value})}
												className='table-edit-input'
											/>
										</td>
										<td data-label='Precio Venta'>
											<input
												type='number'
												step='0.01'
												value={editForm.precioVenta}
												onChange={(e) => setEditForm({...editForm, precioVenta: e.target.value})}
												className='table-edit-input'
											/>
										</td>
										<td data-label='Proveedor'>
											<select
												value={editForm.proveedorId}
												onChange={(e) => setEditForm({...editForm, proveedorId: e.target.value})}
											>
												<option value=''>Sin proveedor</option>
												{proveedores.map((proveedor) => (
													<option key={proveedor.id} value={proveedor.id}>{proveedor.nombre}</option>
												))}
											</select>
										</td>
										<td data-label='Activo'>{item.activo ? 'Si' : 'No'}</td>
										<td className='text-center' data-label='Acciones'>
											<div className='table-actions centered'>
												<button className='button-green' onClick={() => saveEdit(item.id)}>Guardar</button>
												<button className='btn-delete' onClick={() => setEditingId(null)}>Cancelar</button>
											</div>
										</td>
									</tr>
								) : (
									<tr key={item.id}>
										<td data-label='Nombre'>{item.nombre}</td>
										<td data-label='SKU'>{item.sku || '-'}</td>
										<td
											data-label='Cantidad'
											className={isLowStock(item) ? 'low-stock-cell' : undefined}
										>
											{item.cantidad}
										</td>
										<td data-label='Stock Min.'>{item.stockMinimo ?? '-'}</td>
										<td data-label='Costo Unit.'>{formatMoney(item.costoUnitario)}</td>
										<td data-label='Precio Venta'>{formatMoney(item.precioVenta)}</td>
										<td data-label='Proveedor'>{item.proveedorNombre || proveedorNombre(item.proveedorId) || '-'}</td>
										<td data-label='Activo'>{item.activo ? 'Si' : 'No'}</td>
										<td className='text-center' data-label='Acciones'>
											{stockAdjustId === item.id ? (
												<div className='table-actions centered stock-adjust-inline'>
													<input
														type='number'
														step='0.01'
														placeholder='+/- cant.'
														value={stockAdjustForm.delta}
														onChange={(e) => setStockAdjustForm({...stockAdjustForm, delta: e.target.value})}
														className='table-edit-input stock-adjust-delta-input'
													/>
													<input
														type='text'
														placeholder='Motivo'
														value={stockAdjustForm.motivo}
														onChange={(e) => setStockAdjustForm({...stockAdjustForm, motivo: e.target.value})}
														className='table-edit-input'
													/>
													<button className='button-green' onClick={() => applyStockAdjust(item.id)}>Aplicar</button>
													<button
														className='btn-delete'
														onClick={() => {
															setStockAdjustId(null);
															setStockAdjustForm({delta: '', motivo: ''});
														}}
													>
														Cancelar
													</button>
												</div>
											) : (
												<div className='table-actions centered'>
													<button className='btn-pill' onClick={() => startEdit(item)}>Editar</button>
													<button
														className='btn-pill'
														onClick={() => {
															setStockAdjustId(item.id);
															setStockAdjustForm({delta: '', motivo: ''});
														}}
													>
														Ajustar Stock
													</button>
													<button
														className='btn-delete'
														onClick={() => handleDesactivar(item.id)}
														disabled={!item.activo}
													>
														Desactivar
													</button>
												</div>
											)}
										</td>
									</tr>
								)
							)
						) : (
							<tr><td colSpan='9' className='empty-cell'>No hay productos en el inventario.</td></tr>
						)}
					</tbody>
				</table>

				<div className='pagination-controls'>
					<button
						disabled={currentPage === 0}
						onClick={() => setCurrentPage((page) => page - 1)}
						className='btn-pagination'
					>
						<FaChevronLeft /> Anterior
					</button>
					<span className='pagination-current'>
						Pagina {currentPage + 1} de {totalPages}
					</span>
					<button
						disabled={currentPage >= totalPages - 1}
						onClick={() => setCurrentPage((page) => page + 1)}
						className='btn-pagination'
					>
						Siguiente <FaChevronRight />
					</button>
				</div>
			</div>
		</div>
	);
}
