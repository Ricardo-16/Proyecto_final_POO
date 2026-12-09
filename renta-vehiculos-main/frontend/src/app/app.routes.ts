import { Routes } from '@angular/router';
import { OfertasComponent } from './pages/ofertas/ofertas.component';
import { RentasComponent } from './pages/rentas/rentas.component';
import { UsuariosComponent } from './pages/usuarios/usuarios.component';
import { VehiculoFormComponent } from './pages/vehiculo-form/vehiculo-form.component';
import { VehiculoListComponent } from './pages/vehiculo-list/vehiculo-list.component';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'vehiculos' },
  { path: 'vehiculos', component: VehiculoListComponent },
  { path: 'vehiculos/nuevo', component: VehiculoFormComponent },
  { path: 'vehiculos/:id/editar', component: VehiculoFormComponent },
  { path: 'rentas', component: RentasComponent },
  { path: 'usuarios', component: UsuariosComponent },
  { path: 'ofertas', component: OfertasComponent },
  { path: '**', redirectTo: 'vehiculos' },
];
