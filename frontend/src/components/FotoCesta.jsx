import { useState } from "react";

export default function FotoCesta({ producto }) {
    const [cargada, setCargada] = useState(null);
    const url = producto?.imagenUrl;
    return <span aria-hidden="true" className="foto-cesta">
        {(!url || url !== cargada) && <span>{producto?.nombre?.[0]}</span>}
        {url && <img src={url} alt="" hidden={url !== cargada} onLoad={() => setCargada(url)} />}
    </span>;
}
