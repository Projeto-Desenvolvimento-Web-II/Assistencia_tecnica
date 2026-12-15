INSERT INTO usuario (nome, email, senha, perfil)
VALUES ('Administrador', 'assistenciatecnica.projeto@gmail.com', '$2b$12$GAFSrN2QWmC50NDXk1t27ubMCKejwlt.dFA64FNyo3x0LnD/bTx7q', 'Admin')
    ON CONFLICT (email) DO NOTHING;