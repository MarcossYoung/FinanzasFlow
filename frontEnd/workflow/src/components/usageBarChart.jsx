function truncateLabel(label, max = 12) {
	if (!label) return '';
	return label.length > max ? `${label.slice(0, max - 1)}…` : label;
}

export default function UsageBarChart({data, height = 260, valueSuffix = ''}) {
	const max = Math.max(1, ...data.map((d) => Number(d.value) || 0));

	if (data.length === 0) {
		return <p className='operator-state'>Sin datos de uso.</p>;
	}

	return (
		<svg
			viewBox={`0 0 1000 ${height}`}
			style={{
				width: '100%',
				height: 'auto',
				backgroundColor: '#fff',
				borderRadius: '8px',
			}}
		>
			<line x1='50' y1={height - 40} x2='950' y2={height - 40} stroke='#dfe6e9' strokeWidth='2' />

			{data.map((d, i) => {
				const groupW = 900 / data.length;
				const barW = Math.min(60, groupW * 0.5);
				const xBase = 50 + i * groupW + (groupW - barW) / 2;
				const value = Number(d.value) || 0;
				const barH = ((height - 80) * value) / max;

				return (
					<g key={d.label ?? i}>
						<title>{d.label}: {value}{valueSuffix}</title>
						<rect
							x={xBase}
							y={height - 40 - barH}
							width={barW}
							height={barH}
							fill='#00b894'
							rx='4'
						/>
						<text
							x={xBase + barW / 2}
							y={height - 45 - barH}
							fontSize='12'
							textAnchor='middle'
							fill='#009f7a'
							fontWeight='bold'
						>
							{value}{valueSuffix}
						</text>
						<text
							x={xBase + barW / 2}
							y={height - 15}
							fontSize='12'
							textAnchor='middle'
							fill='#2d3436'
							fontWeight='500'
						>
							{truncateLabel(d.label)}
						</text>
					</g>
				);
			})}
		</svg>
	);
}
