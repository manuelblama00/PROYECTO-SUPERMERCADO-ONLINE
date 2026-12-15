export default function GenerarMenu({ ocupado, acepta, setAcepta, generar, error }) {
    return ocupado ? <div role="status">Buscando platos y comparando precios…
        <progress aria-label="Generando menú" /></div> : <>
        <button className="principal" onClick={() => generar(false)}>Crear menú clásico</button>
        <label className="permiso"><input type="checkbox" checked={acepta}
            onChange={e => setAcepta(e.target.checked)} /> Acepto enviar nombres e identificadores de recetas a OpenRouter y al proveedor gratuito.</label>
        <button disabled={!acepta} onClick={() => generar(true)}>Generar con IA</button>
        {error && <p role="alert">{error}</p>}
    </>;
}
