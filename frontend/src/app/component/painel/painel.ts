
import { Component, OnInit, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import {
    LucideUsersRound,
    LucideClipboardList,
    LucideMonitor,
    LucideCalendarDays,
    LucideArrowRight
} from '@lucide/angular';

import { ClienteService } from '../clientes/cliente-service';
import { OrdemService } from '../ordens/orderns-service';
import { AparelhoService } from '../aparelhos/aparelhos-service';

@Component({
    selector: 'app-painel',
    imports: [
        RouterLink,
        LucideUsersRound,
        LucideClipboardList,
        LucideMonitor,
        LucideCalendarDays,
        LucideArrowRight
    ],
    templateUrl: './painel.html',
    styleUrl: './painel.scss'
})
export class Painel implements OnInit {

    private readonly clienteService = inject(ClienteService);
    private readonly ordemService = inject(OrdemService);
    private readonly aparelhoService = inject(AparelhoService);

    readonly clientes = this.clienteService.listar();
    readonly ordens = this.ordemService.listar();
    readonly aparelhos = this.aparelhoService.listar();

    readonly dataAtual = new Intl.DateTimeFormat('pt-BR', {
        dateStyle: 'full'
    }).format(new Date());


    readonly totalClientes = computed(() =>
        this.clientes().length
    );

    readonly totalAparelhos = computed(() =>
        this.aparelhos().length
    );

    readonly totalOrdens = computed(() =>
        this.ordens().length
    );

    readonly ordensEmAtendimento = computed(() =>
        this.ordens().filter(ordem => {
            const situacao = this.normalizarSituacao(ordem.status);

            return situacao === 'EM_EXECUCAO' 
                   
        }).length
    );





    readonly ordensRecentes = computed(() =>
        [...this.ordens()]
            .sort((a, b) =>
                b.dataAbertura.localeCompare(a.dataAbertura)
            )
            .slice(0, 5)
            .map(ordem => ({
                ...ordem,

                numero: `OS-${String(ordem.id).padStart(4, '0')}`,

                cliente: ordem.clienteNome ??
                    `Cliente #${ordem.clienteId ?? '?'}`,

                aparelho: [
                    ordem.aparelho
                ].filter(Boolean).join(' ') ||
                    `Aparelho #${ordem.aparelhoId}`,

                tecnico: ordem.tecnicoNome ??
                    `Técnico #${ordem.tecnicoId}`,

                abertura: this.formatarData(ordem.dataAbertura),

                status: this.formatarSituacao(
                    ordem.status
                )
            }))
    );

    readonly distribuicaoOrdens = computed(() => {

        const ordens = this.ordens();
        console.log(ordens)
        const total = ordens.length;

        const situacoes = [
            {
                nome: 'Abertas',
                status: 'Aberta',
                classe: 'aberta',
                valores: ['ABERTA']
            },
            {
                nome: 'Em execução',
                status: 'Em execução',
                classe: 'Em execução',
                valores: ['EM_EXECUCAO']
            },
            {
                nome: 'Concluídas',
                status: 'Concluída',
                classe: 'concluida',
                valores: ['CONCLUIDA']
            },
            {
                nome: 'Entregues',
                status: 'Entregue',
                classe: 'entregue',
                valores: ['ENTREGUE']
            }
        ];

        return situacoes.map(situacao => {

            const quantidade = ordens.filter(ordem =>
                situacao.valores.includes(
                    this.normalizarSituacao(ordem.status)
                )
            ).length;

            return {
                nome: situacao.nome,
                status: situacao.status,
                classe: situacao.classe,
                quantidade,
                percentual: total > 0
                    ? Math.round((quantidade / total) * 100)
                    : 0
            };
        });
    });

    ngOnInit(): void {
        this.ordemService.carregar();
        this.aparelhoService.carregar();
    }

    private normalizarSituacao(situacao: string): string {
        return (situacao ?? '')
            .normalize('NFD')
            .replace(/[\u0300-\u036f]/g, '')
            .trim()
            .toUpperCase()
            .replace(/[\s-]+/g, '_');
    }

    private formatarSituacao(situacao: string): string {
        const valor = this.normalizarSituacao(situacao);

        const nomes: Record<string, string> = {
            ABERTA: 'Aberta',
            EM_EXECUCAO: 'Em_execucao',
            CONCLUIDO: 'Concluído',
            CANCELADO: 'Cancelado'
        };

        return nomes[valor] ?? situacao.replace(/_/g, ' ');
    }

    formatarData(data: string): string {
        if (!data) {
            return '';
        }

        const dataISO = data.slice(0, 10);
        const partes = dataISO.split('-');

        if (partes.length !== 3) {
            return data;
        }

        const [ano, mes, dia] = partes;

        return `${dia}/${mes}/${ano}`;
    }
}
