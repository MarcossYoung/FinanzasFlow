import React, {useState, useEffect, useContext, useCallback, useMemo} from 'react';
import axios from 'axios';
import {FaChevronLeft, FaChevronRight} from 'react-icons/fa';
import {UserContext} from '../UserProvider';
import {BASE_URL} from '../api/config';
import StatCard from '../components/statCard';

const PAGE_SIZE = 10;

const emptyForm = {
	nombre: '',
	cuit: '',
	contactoNombre: '',
	telefono: '',
	email: '',
	condicionesPago: '',
	notas: '',
};

const asList = (data) => data?.content ?? data ?? [];

export default function ProveedoresManager() {
	const {user} = useContext(UserContext);

	const [proveedores, setProveedores] = useState([]);
	const [loading, setLoading] = useState(true);
	const [currentPage, setCurrentPage] = useState(0);
	const [editingId, setEditingId] = useState(null);
	const [editForm, setEditForm] = useState({});
	const [showManualForm, setShowManualForm] = useState(false);
	const [formData, setFormData] = useState(emptyForm);

	const fetchProveedores = useCallback(async () => {
		try {
			setLoading(true);
			const res = await axios.get(`${BASE_URL}/api/proveedores`, {
				headers: {Authorization: `Bearer ${user.token}`},
			});
			setProveedores(asList(res.data));
		} catch (err) {
			console.error('Error fetching proveedores', err);
		} finally {
			setLoading(false);
		}
	}, [user.token]);

	useEffect(() => {
		fetchProveedores();
	}, [fetchProveedores]);

	const totalPages = Math.max(1, Math.ceil(proveedores.length / PAGE_SIZE));
	const pagedProveedores = useMemo(
		() => proveedores.slice(currentPage * PAGE_SIZE, (currentPage + 1) * PAGE_SIZE),
		[proveedores, currentPage],
	);

	useEffect(() => {
		if (currentPage > totalPages - 1) {
			setCurrentPage(Math.max(0, totalPages - 1));
		}
	}, [currentPage, totalPages]);

	const handleSubmit = async (e) => {
		e.preventDefault();
		try {
			await axios.post(`${BASE_URL}/api/proveedores`, formData, {
				headers: {Authorization: `Bearer ${user.token}`},
			});
			setFormData(emptyForm);
			setCurrentPage(0);
			fetchProveedores();
		} catch {
			alert('Error al guardar proveedor');
		}
	};

	const handleDesactivar = async (id) => {
		if (!window.confirm('Desactivar este proveedor?')) return;
		try {
			await axios.patch(`${BASE_URL}/api/proveedores/${id}/desactivar`, null, {
				headers: {Authorization: `Bearer ${user.token}`},
			});
			fetchProveedores();
		} catch (err) {
			console.error(err);
			alert('No se pudo desactivar el proveedor.');
		}
	};

	const startEdit = (proveedor) => {
		setEditingId(proveedor.id);
		setEditForm({
			nombre: proveedor.nombre || '',
			cuit: proveedor.cuit || '',
			contactoNombre: proveedor.contactoNombre || '',
			telefono: proveedor.telefono || '',
			email: proveedor.email || '',
			condicionesPago: proveedor.condicionesPago || '',
			notas: proveedor.notas || '',
		});
	};

	const saveEdit = async (id) => {
		try {
			await axios.put(`${BASE_URL}/api/proveedores/${id}`, editForm, {
				headers: {Authorization: `Bearer ${user.token}`},
			});
			setEditingId(null);
			fetchProveedores();
		} catch {
			alert('Error al guardar');
		}
	};

	const activeCount = proveedores.filter((proveedor) => proveedor.activo).length;

	return (
		<div className='fit-view costs-page'>
			<div className='page-header costs-header-row'>
				<h2 className='page-title'>Proveedores</h2>
			</div>

			<div className='kpi-grid costs-kpi-row'>
				<StatCard title='Proveedores Activos' value={activeCount} borderColor='#00b894' />
				<StatCard title='Total de Proveedores' value={proveedores.length} borderColor='#636e72' />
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
								<label>CUIT</label>
								<input
									type='text'
									value={formData.cuit}
									onChange={(e) => setFormData({...formData, cuit: e.target.value})}
								/>
							</div>
						</div>
						<div className='costs-form-row'>
							<div className='input-group'>
								<label>Contacto</label>
								<input
									type='text'
									value={formData.contactoNombre}
									onChange={(e) => setFormData({...formData, contactoNombre: e.target.value})}
								/>
							</div>
							<div className='input-group'>
								<label>Telefono</label>
								<input
									type='text'
									value={formData.telefono}
									onChange={(e) => setFormData({...formData, telefono: e.target.value})}
								/>
							</div>
						</div>
						<div className='costs-form-row'>
							<div className='input-group'>
								<label>Email</label>
								<input
									type='email'
									value={formData.email}
									onChange={(e) => setFormData({...formData, email: e.target.value})}
								/>
							</div>
							<div className='input-group'>
								<label>Condiciones de pago</label>
								<input
									type='text'
									placeholder='Ej: 30 dias'
									value={formData.condicionesPago}
									onChange={(e) => setFormData({...formData, condicionesPago: e.target.value})}
								/>
							</div>
						</div>
						<div className='input-group'>
							<label>Notas</label>
							<textarea
								rows='3'
								value={formData.notas}
								onChange={(e) => setFormData({...formData, notas: e.target.value})}
							/>
						</div>
						<button type='submit' className='button-green'>
							Agregar Proveedor
						</button>
					</form>
				)}
			</div>

			<div className='panel costs-table-panel'>
				<div className='costs-table-header'>
					<h3 className='card-section-title'>Listado de Proveedores</h3>
				</div>
				<div className='costs-table-scroll'>
				<table className='orders-table mobile-card-table'>
					<thead>
						<tr>
							<th>Nombre</th>
							<th>CUIT</th>
							<th>Contacto</th>
							<th>Telefono</th>
							<th>Email</th>
							<th>Condiciones</th>
							<th>Activo</th>
							<th className='text-center'>Acciones</th>
						</tr>
					</thead>
					<tbody>
						{loading ? (
							<tr><td colSpan='8' className='empty-cell'>Cargando...</td></tr>
						) : pagedProveedores.length > 0 ? (
							pagedProveedores.map((proveedor) =>
								editingId === proveedor.id ? (
									<tr key={proveedor.id} className='table-edit-row'>
										<td data-label='Nombre'>
											<input
												type='text'
												value={editForm.nombre}
												onChange={(e) => setEditForm({...editForm, nombre: e.target.value})}
												className='table-edit-input'
											/>
										</td>
										<td data-label='CUIT'>
											<input
												type='text'
												value={editForm.cuit}
												onChange={(e) => setEditForm({...editForm, cuit: e.target.value})}
												className='table-edit-input'
											/>
										</td>
										<td data-label='Contacto'>
											<input
												type='text'
												value={editForm.contactoNombre}
												onChange={(e) => setEditForm({...editForm, contactoNombre: e.target.value})}
												className='table-edit-input'
											/>
										</td>
										<td data-label='Telefono'>
											<input
												type='text'
												value={editForm.telefono}
												onChange={(e) => setEditForm({...editForm, telefono: e.target.value})}
												className='table-edit-input'
											/>
										</td>
										<td data-label='Email'>
											<input
												type='email'
												value={editForm.email}
												onChange={(e) => setEditForm({...editForm, email: e.target.value})}
												className='table-edit-input'
											/>
										</td>
										<td data-label='Condiciones'>
											<input
												type='text'
												value={editForm.condicionesPago}
												onChange={(e) => setEditForm({...editForm, condicionesPago: e.target.value})}
												className='table-edit-input'
											/>
										</td>
										<td data-label='Activo'>{proveedor.activo ? 'Si' : 'No'}</td>
										<td className='text-center' data-label='Acciones'>
											<div className='table-actions centered'>
												<button className='button-green' onClick={() => saveEdit(proveedor.id)}>Guardar</button>
												<button className='btn-delete' onClick={() => setEditingId(null)}>Cancelar</button>
											</div>
										</td>
									</tr>
								) : (
									<tr key={proveedor.id}>
										<td data-label='Nombre'>{proveedor.nombre}</td>
										<td data-label='CUIT'>{proveedor.cuit || '-'}</td>
										<td data-label='Contacto'>{proveedor.contactoNombre || '-'}</td>
										<td data-label='Telefono'>{proveedor.telefono || '-'}</td>
										<td data-label='Email'>{proveedor.email || '-'}</td>
										<td data-label='Condiciones'>{proveedor.condicionesPago || '-'}</td>
										<td data-label='Activo'>{proveedor.activo ? 'Si' : 'No'}</td>
										<td className='text-center' data-label='Acciones'>
											<div className='table-actions centered'>
												<button className='btn-pill' onClick={() => startEdit(proveedor)}>Editar</button>
												<button
													className='btn-delete'
													onClick={() => handleDesactivar(proveedor.id)}
													disabled={!proveedor.activo}
												>
													Desactivar
												</button>
											</div>
										</td>
									</tr>
								)
							)
						) : (
							<tr><td colSpan='8' className='empty-cell'>No hay proveedores registrados.</td></tr>
						)}
					</tbody>
				</table>
				</div>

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
