// Parâmetros do aviso de chuva. O aviso acompanha a situação oficial, nunca a substitui.
export const chuva = {
  limiarMm: 10,      // a partir de quantos mm acumulados o aviso aparece
  janelaHoras: 48,   // quantas horas para trás contar
  locais: {          // onde medir a chuva de cada cidade: centro da orla
    'vitoria': { latitude: -20.30, longitude: -40.29 },
    'vila-velha': { latitude: -20.38, longitude: -40.31 },
    'serra': { latitude: -20.15, longitude: -40.18 },
  },
};
