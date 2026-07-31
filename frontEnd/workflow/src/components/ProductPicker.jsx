import {useEffect, useRef, useState} from 'react';
import axios from 'axios';
import {BASE_URL} from '../api/config';

export default function ProductPicker({query, onQueryChange, onSelect, headers}) {
	const [results, setResults] = useState([]);
	const [open, setOpen] = useState(false);
	const containerRef = useRef(null);
	const debounceRef = useRef(null);

	useEffect(() => {
		const handleClickOutside = (e) => {
			if (containerRef.current && !containerRef.current.contains(e.target)) {
				setOpen(false);
			}
		};
		document.addEventListener('mousedown', handleClickOutside);
		return () => document.removeEventListener('mousedown', handleClickOutside);
	}, []);

	useEffect(() => () => {
		if (debounceRef.current) clearTimeout(debounceRef.current);
	}, []);

	const handleQueryChange = (e) => {
		const q = e.target.value;
		onQueryChange(q);
		setOpen(true);

		if (debounceRef.current) clearTimeout(debounceRef.current);
		if (!q.trim()) {
			setResults([]);
			return;
		}
		debounceRef.current = setTimeout(async () => {
			try {
				const res = await axios.get(`${BASE_URL}/api/inventario/search`, {
					headers,
					params: {q: q.trim()},
				});
				setResults(res.data || []);
			} catch (err) {
				console.error('Error searching inventario:', err);
			}
		}, 300);
	};

	const selectProduct = (product) => {
		onSelect(product);
		setResults([]);
		setOpen(false);
	};

	return (
		<div className='customer-picker product-picker' ref={containerRef}>
			<input
				type='text'
				value={query}
				onChange={handleQueryChange}
				onFocus={() => query?.trim() && setOpen(true)}
				placeholder='Descripcion o buscar producto en inventario'
				autoComplete='off'
			/>
			{open && results.length > 0 && (
				<ul className='customer-picker-results'>
					{results.map((product) => (
						<li key={product.id} onClick={() => selectProduct(product)}>
							<span>{product.nombre}</span>
							<small className='customer-picker-meta'>
								{product.sku ? `${product.sku} - ` : ''}Stock: {product.cantidad}
								{product.serialTracked ? ' (IMEI)' : ''}
							</small>
						</li>
					))}
				</ul>
			)}
		</div>
	);
}
