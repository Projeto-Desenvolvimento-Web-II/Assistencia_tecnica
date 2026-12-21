import { Routes } from '@angular/router';

import { Login } from './component/login/login';
import { Clientes } from './component/clientes/clientes';
import { LayoutPrincipal } from './layout/layout-principal/layout-principal';
import { Servicos} from './component/servico/servico';
import { Ordens } from './component/ordens/ordens';
import { Aparelhos } from './component/aparelhos/aparelhos';
import { Tecnicos } from './component/tecnicos/tecnicos';
import { Painel } from './component/painel/painel';
import {  Usuarios } from './component/usuario/usuario';

export const routes: Routes = [
    {
        path: '',
        redirectTo: 'login',
        pathMatch: 'full'
    },

    {
        path: 'login',
        component: Login
    },

    {
        path: '',
        component: LayoutPrincipal,
        children: [
            {
                path: 'clientes',
                component: Clientes
            }, 
            {
                path: 'servicos',
                component: Servicos
            },
            {
                path: 'ordens',
                component: Ordens
            },
            {
                path: 'aparelhos',
                component: Aparelhos
            },
            {
                path: 'tecnicos',
                component: Tecnicos
            }
            ,{
                path: 'painel',
                component: Painel
            },
            {
                path: 'usuarios',
                component:Usuarios
            },
           {
                path: 'ordens/:id',
                loadComponent: () =>
                    import('./component/ordens/detalhes-ordem/detalhes-ordem')
                        .then(m => m.DetalhesOrdem)
            }
            
        ]
    }
];