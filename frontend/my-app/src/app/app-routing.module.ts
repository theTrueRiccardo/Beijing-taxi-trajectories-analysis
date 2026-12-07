import { HeatMapComponent } from './heat-map/heat-map.component';
import { TaxiProfileComponent } from './taxi-profile/taxi-profile.component';
import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Routes } from '@angular/router';
import { HomeComponent } from './home/home.component';
import { DimensionalAnalysisComponent } from './dimensional-analysis/dimensional-analysis.component';
import { MachineLearningComponent } from './machine-learning/machine-learning.component';



const routes: Routes = [
  { path: 'schedaTaxi', component: TaxiProfileComponent },
  { path: 'analisiDimensionale', component: DimensionalAnalysisComponent },
  { path: 'machineLearning', component: MachineLearningComponent },
  { path: 'home', component: HomeComponent },
  { path: 'heatMap', component: HeatMapComponent },
  { path: '', redirectTo: 'home', pathMatch: 'full' }];


@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule] })
export class AppRoutingModule { }
